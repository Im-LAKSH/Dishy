package com.dishy;

import com.dishy.dto.AddToCartRequest;
import com.dishy.dto.CreateOrderRequest;
import com.dishy.dto.LoginRequest;
import com.dishy.dto.MenuItemDto;
import com.dishy.dto.RegisterRequest;
import com.dishy.entity.MenuItem;
import com.dishy.entity.User;
import com.dishy.repository.MenuItemRepository;
import com.dishy.repository.RestaurantRepository;
import com.dishy.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class DishyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockHttpSession loginAs(String email, String password) throws Exception {
        LoginRequest req = LoginRequest.builder().email(email).password(password).build();
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void fullAuthCartOrderAndOwnershipFlow() throws Exception {
        // 1. Register new customer — verifies BCrypt hashing and forced CUSTOMER role
        String email = "regression.buyer@example.com";
        RegisterRequest registerReq = RegisterRequest.builder()
                .name("Regression Buyer")
                .email(email)
                .password("safePass123")
                .address("100 Test Lane")
                .phone("555-8800")
                .build();

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        MockHttpSession buyerSession = (MockHttpSession) regResult.getRequest().getSession(false);
        assertThat(buyerSession).isNotNull();

        User persisted = userRepository.findByEmail(email).orElseThrow();
        assertThat(persisted.getPassword()).isNotEqualTo("safePass123");
        assertThat(passwordEncoder.matches("safePass123", persisted.getPassword())).isTrue();

        // 2. Duplicate registration returns 400
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isBadRequest());

        // 3. Invalid password returns 401
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                LoginRequest.builder().email(email).password("wrong").build())))
                .andExpect(status().isUnauthorized());

        // 4. Customer cannot create a restaurant
        mockMvc.perform(post("/api/restaurants")
                        .with(csrf())
                        .session(buyerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Blocked Kitchen\",\"cuisine\":\"Test\"}"))
                .andExpect(status().isForbidden());

        // 5. Cross-owner menu edit blocked (Marco owns Bella Italia, not Sakura Sushi Bar)
        var sakura = restaurantRepository.findAll().stream()
                .filter(r -> r.getName().contains("Sakura"))
                .findFirst().orElseThrow();
        var bella = restaurantRepository.findAll().stream()
                .filter(r -> r.getName().contains("Bella"))
                .findFirst().orElseThrow();

        MockHttpSession marcoSession = loginAs("marco@bellaitalia.com", "owner123");
        MenuItemDto sneakyDish = MenuItemDto.builder().name("Sneaky Roll").price(new BigDecimal("9.99")).build();
        mockMvc.perform(post("/api/restaurants/" + sakura.getId() + "/menu-items")
                        .with(csrf())
                        .session(marcoSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sneakyDish)))
                .andExpect(status().isForbidden());

        // 6. Single-restaurant cart enforcement (Bella -> Sakura clears Bella items)
        List<MenuItem> bellaItems = menuItemRepository.findByRestaurantId(bella.getId());
        List<MenuItem> sakuraItems = menuItemRepository.findByRestaurantId(sakura.getId());

        mockMvc.perform(post("/api/carts/me/items")
                        .with(csrf())
                        .session(buyerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                AddToCartRequest.builder().menuItemId(bellaItems.get(0).getId()).quantity(2).build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurantId").value(bella.getId()))
                .andExpect(jsonPath("$.items.size()").value(1));

        mockMvc.perform(post("/api/carts/me/items")
                        .with(csrf())
                        .session(buyerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                AddToCartRequest.builder().menuItemId(sakuraItems.get(0).getId()).quantity(1).build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurantId").value(sakura.getId()))
                .andExpect(jsonPath("$.items.size()").value(1));

        // 7. Place order persists address/phone/instructions & clears cart
        CreateOrderRequest orderReq = CreateOrderRequest.builder()
                .deliveryAddress("221B Baker St")
                .contactPhone("555-9911")
                .deliveryInstructions("Ring twice")
                .build();

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .with(csrf())
                        .session(buyerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.deliveryAddress").value("221B Baker St"))
                .andExpect(jsonPath("$.contactPhone").value("555-9911"))
                .andExpect(jsonPath("$.deliveryInstructions").value("Ring twice"))
                .andReturn();

        JsonNode orderJson = objectMapper.readTree(orderResult.getResponse().getContentAsString());
        long orderId = orderJson.get("id").asLong();

        mockMvc.perform(get("/api/carts/me").session(buyerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.size()").value(0));

        // 8. Another customer (Alex) cannot read or cancel Regression Buyer's order
        MockHttpSession alexSession = loginAs("alex@example.com", "customer123");
        mockMvc.perform(get("/api/orders/" + orderId).session(alexSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/orders/" + orderId + "/cancel").with(csrf()).session(alexSession))
                .andExpect(status().isForbidden());

        // 9. Buyer cancels order; double-cancel returns 400
        mockMvc.perform(put("/api/orders/" + orderId + "/cancel").with(csrf()).session(buyerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mockMvc.perform(put("/api/orders/" + orderId + "/cancel").with(csrf()).session(buyerSession))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectMutatingRequestWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alex@example.com\",\"password\":\"customer123\"}"))
                .andExpect(status().isForbidden());
    }
}
