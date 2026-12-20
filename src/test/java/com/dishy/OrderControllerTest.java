package com.dishy;

import com.dishy.config.DishyUserDetails;
import com.dishy.config.SecurityConfig;
import com.dishy.controller.OrderController;
import com.dishy.dto.CreateOrderRequest;
import com.dishy.dto.OrderDto;
import com.dishy.dto.OrderItemDto;
import com.dishy.entity.User;
import com.dishy.exception.ResourceNotFoundException;
import com.dishy.service.OrderService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderService orderService;

    private DishyUserDetails customer(Long id) {
        return new DishyUserDetails(User.builder().id(id).email("u" + id + "@dishy.com").password("pw").role("CUSTOMER").name("User " + id).build());
    }

    @Test
    void shouldRejectUnauthenticatedOrderCreation() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldCreateOrderFromCart() throws Exception {
        CreateOrderRequest request = CreateOrderRequest.builder()
                .deliveryAddress("789 Oak St")
                .contactPhone("555-1234")
                .deliveryInstructions("Leave at door")
                .build();

        OrderItemDto itemDto = OrderItemDto.builder()
                .id(1L)
                .menuItemId(10L)
                .menuItemName("Margherita Pizza")
                .price(new BigDecimal("12.99"))
                .quantity(2)
                .subtotal(new BigDecimal("25.98"))
                .build();

        OrderDto orderDto = OrderDto.builder()
                .id(50L)
                .userId(5L)
                .restaurantId(1L)
                .restaurantName("Test Bistro")
                .status("PLACED")
                .totalAmount(new BigDecimal("25.98"))
                .deliveryAddress("789 Oak St")
                .contactPhone("555-1234")
                .deliveryInstructions("Leave at door")
                .createdAt(LocalDateTime.now())
                .items(List.of(itemDto))
                .build();

        when(orderService.createOrderFromCart(eq(5L), any())).thenReturn(orderDto);

        mockMvc.perform(post("/api/orders")
                        .with(csrf())
                        .with(user(customer(5L)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.contactPhone").value("555-1234"))
                .andExpect(jsonPath("$.totalAmount").value(25.98));
    }

    @Test
    void shouldCancelOrder() throws Exception {
        OrderDto cancelled = OrderDto.builder()
                .id(50L)
                .userId(5L)
                .status("CANCELLED")
                .totalAmount(new BigDecimal("25.98"))
                .build();

        when(orderService.cancelOrder(eq(50L), any(DishyUserDetails.class))).thenReturn(cancelled);

        mockMvc.perform(put("/api/orders/50/cancel").with(csrf()).with(user(customer(5L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void shouldGetOrderById() throws Exception {
        OrderDto orderDto = OrderDto.builder()
                .id(50L)
                .userId(5L)
                .status("PLACED")
                .totalAmount(new BigDecimal("25.98"))
                .build();

        when(orderService.getOrderById(eq(50L), any(DishyUserDetails.class))).thenReturn(orderDto);

        mockMvc.perform(get("/api/orders/50").with(user(customer(5L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.status").value("PLACED"));
    }

    @Test
    void shouldReturn404WhenOrderNotFound() throws Exception {
        when(orderService.getOrderById(eq(99L), any(DishyUserDetails.class)))
                .thenThrow(new ResourceNotFoundException("Order not found with id: 99"));

        mockMvc.perform(get("/api/orders/99").with(user(customer(5L))))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldGetOrdersByUserId() throws Exception {
        OrderDto orderDto = OrderDto.builder()
                .id(50L)
                .userId(5L)
                .status("PLACED")
                .totalAmount(new BigDecimal("25.98"))
                .build();

        when(orderService.getOrdersByUserId(5L)).thenReturn(List.of(orderDto));

        mockMvc.perform(get("/api/orders/user/5").with(user(customer(5L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(1))
                .andExpect(jsonPath("$[0].id").value(50));
    }
}
