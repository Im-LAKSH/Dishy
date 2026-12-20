package com.dishy;

import com.dishy.config.DishyUserDetails;
import com.dishy.config.SecurityConfig;
import com.dishy.controller.CartController;
import com.dishy.dto.AddToCartRequest;
import com.dishy.dto.CartDto;
import com.dishy.dto.CartItemDto;
import com.dishy.dto.UpdateCartItemRequest;
import com.dishy.entity.User;
import com.dishy.service.CartService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CartController.class)
@Import(SecurityConfig.class)
class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CartService cartService;

    private DishyUserDetails userWithId(Long id) {
        return new DishyUserDetails(User.builder().id(id).email("u" + id + "@dishy.com").password("pw").role("CUSTOMER").name("User " + id).build());
    }

    @Test
    void shouldRejectUnauthenticatedCartAccess() throws Exception {
        mockMvc.perform(get("/api/carts/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldForbidAccessingAnotherUsersCart() throws Exception {
        mockMvc.perform(get("/api/carts/user/99").with(user(userWithId(5L))))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldGetCartByUserId() throws Exception {
        CartItemDto itemDto = CartItemDto.builder()
                .id(100L)
                .menuItemId(10L)
                .menuItemName("Burger")
                .price(new BigDecimal("9.99"))
                .quantity(2)
                .subtotal(new BigDecimal("19.98"))
                .build();

        CartDto cartDto = CartDto.builder()
                .id(1L)
                .userId(5L)
                .restaurantId(1L)
                .restaurantName("Test Bistro")
                .items(List.of(itemDto))
                .total(new BigDecimal("19.98"))
                .build();

        when(cartService.getCartByUserId(5L)).thenReturn(cartDto);

        mockMvc.perform(get("/api/carts/user/5").with(user(userWithId(5L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(5))
                .andExpect(jsonPath("$.total").value(19.98))
                .andExpect(jsonPath("$.items[0].menuItemName").value("Burger"));
    }

    @Test
    void shouldAddItemToMyCart() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .menuItemId(10L)
                .quantity(2)
                .build();

        CartItemDto itemDto = CartItemDto.builder()
                .id(100L)
                .menuItemId(10L)
                .menuItemName("Burger")
                .price(new BigDecimal("9.99"))
                .quantity(2)
                .subtotal(new BigDecimal("19.98"))
                .build();

        CartDto updatedCart = CartDto.builder()
                .id(1L)
                .userId(5L)
                .items(List.of(itemDto))
                .total(new BigDecimal("19.98"))
                .build();

        when(cartService.addItemToCart(eq(5L), any(AddToCartRequest.class))).thenReturn(updatedCart);

        mockMvc.perform(post("/api/carts/me/items")
                        .with(csrf())
                        .with(user(userWithId(5L)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(19.98));
    }

    @Test
    void shouldUpdateItemQuantity() throws Exception {
        UpdateCartItemRequest request = UpdateCartItemRequest.builder()
                .quantity(3)
                .build();

        CartItemDto itemDto = CartItemDto.builder()
                .id(100L)
                .menuItemId(10L)
                .menuItemName("Burger")
                .price(new BigDecimal("9.99"))
                .quantity(3)
                .subtotal(new BigDecimal("29.97"))
                .build();

        CartDto updatedCart = CartDto.builder()
                .id(1L)
                .userId(5L)
                .items(List.of(itemDto))
                .total(new BigDecimal("29.97"))
                .build();

        when(cartService.updateItemQuantity(eq(5L), eq(100L), any(UpdateCartItemRequest.class))).thenReturn(updatedCart);

        mockMvc.perform(put("/api/carts/user/5/items/100")
                        .with(csrf())
                        .with(user(userWithId(5L)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(29.97));
    }

    @Test
    void shouldRemoveItemFromCart() throws Exception {
        CartDto emptyCart = CartDto.builder()
                .id(1L)
                .userId(5L)
                .items(List.of())
                .total(BigDecimal.ZERO)
                .build();

        when(cartService.removeItemFromCart(5L, 100L)).thenReturn(emptyCart);

        mockMvc.perform(delete("/api/carts/user/5/items/100").with(csrf()).with(user(userWithId(5L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.size()").value(0));
    }

    @Test
    void shouldClearCart() throws Exception {
        doNothing().when(cartService).clearCart(5L);

        mockMvc.perform(delete("/api/carts/user/5").with(csrf()).with(user(userWithId(5L))))
                .andExpect(status().isNoContent());
    }
}
