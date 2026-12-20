package com.dishy;

import com.dishy.config.DishyUserDetails;
import com.dishy.config.SecurityConfig;
import com.dishy.controller.UserController;
import com.dishy.dto.OrderDto;
import com.dishy.dto.UserDto;
import com.dishy.entity.User;
import com.dishy.exception.ResourceNotFoundException;
import com.dishy.service.OrderService;
import com.dishy.service.UserService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private OrderService orderService;

    private DishyUserDetails principal(Long id, String role) {
        return new DishyUserDetails(User.builder().id(id).email("u" + id + "@dishy.com").password("pw").role(role).name("User " + id).build());
    }

    @Test
    void shouldCreateUserAsAdmin() throws Exception {
        UserDto inputDto = UserDto.builder()
                .name("Alice Smith")
                .email("alice@example.com")
                .address("100 Park Ave")
                .phone("555-0199")
                .build();

        UserDto savedDto = UserDto.builder()
                .id(1L)
                .name("Alice Smith")
                .email("alice@example.com")
                .address("100 Park Ave")
                .phone("555-0199")
                .build();

        when(userService.createUser(any(UserDto.class))).thenReturn(savedDto);

        mockMvc.perform(post("/api/users")
                        .with(csrf())
                        .with(user(principal(99L, "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inputDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alice Smith"))
                .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void shouldForbidCustomerListingAllUsers() throws Exception {
        mockMvc.perform(get("/api/users").with(user(principal(1L, "CUSTOMER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldGetOwnUserById() throws Exception {
        UserDto dto = UserDto.builder()
                .id(1L)
                .name("Alice Smith")
                .email("alice@example.com")
                .build();

        when(userService.getUserById(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/users/1").with(user(principal(1L, "CUSTOMER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Smith"))
                .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void shouldReturn404WhenUserNotFoundAsAdmin() throws Exception {
        when(userService.getUserById(99L))
                .thenThrow(new ResourceNotFoundException("User not found with id: 99"));

        mockMvc.perform(get("/api/users/99").with(user(principal(1L, "ADMIN"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldGetAllUsersAsAdmin() throws Exception {
        UserDto dto = UserDto.builder()
                .id(1L)
                .name("Alice Smith")
                .email("alice@example.com")
                .build();

        when(userService.getAllUsers()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/users").with(user(principal(1L, "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(1))
                .andExpect(jsonPath("$[0].name").value("Alice Smith"));
    }

    @Test
    void shouldGetUserOrders() throws Exception {
        OrderDto orderDto = OrderDto.builder()
                .id(50L)
                .userId(1L)
                .status("PLACED")
                .totalAmount(new BigDecimal("25.98"))
                .build();

        when(orderService.getOrdersByUserId(1L)).thenReturn(List.of(orderDto));

        mockMvc.perform(get("/api/users/1/orders").with(user(principal(1L, "CUSTOMER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(1))
                .andExpect(jsonPath("$[0].id").value(50));
    }
}
