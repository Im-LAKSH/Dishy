package com.dishy.controller;

import com.dishy.config.DishyUserDetails;
import com.dishy.dto.CreateOrderRequest;
import com.dishy.dto.OrderDto;
import com.dishy.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderDto> createMyOrder(
            @AuthenticationPrincipal DishyUserDetails currentUser,
            @RequestBody(required = false) CreateOrderRequest request) {
        OrderDto createdOrder = orderService.createOrderFromCart(requireUser(currentUser).getId(), request);
        return new ResponseEntity<>(createdOrder, HttpStatus.CREATED);
    }

    @GetMapping("/me")
    public ResponseEntity<List<OrderDto>> getMyOrders(
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        return ResponseEntity.ok(orderService.getOrdersByUserId(requireUser(currentUser).getId()));
    }

    @PostMapping("/user/{userId}")
    public ResponseEntity<OrderDto> createOrder(
            @PathVariable Long userId,
            @RequestBody(required = false) CreateOrderRequest request,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        verifySameUserOrAdmin(userId, currentUser);
        OrderDto createdOrder = orderService.createOrderFromCart(userId, request);
        return new ResponseEntity<>(createdOrder, HttpStatus.CREATED);
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<OrderDto> cancelOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        return ResponseEntity.ok(orderService.cancelOrder(id, currentUser));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDto> getOrderById(
            @PathVariable Long id,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        return ResponseEntity.ok(orderService.getOrderById(id, currentUser));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<OrderDto>> getOrdersByUserId(
            @PathVariable Long userId,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        verifySameUserOrAdmin(userId, currentUser);
        return ResponseEntity.ok(orderService.getOrdersByUserId(userId));
    }

    private DishyUserDetails requireUser(DishyUserDetails currentUser) {
        if (currentUser == null) {
            throw new AccessDeniedException("Please sign in to access orders");
        }
        return currentUser;
    }

    private void verifySameUserOrAdmin(Long userId, DishyUserDetails currentUser) {
        DishyUserDetails user = requireUser(currentUser);
        if (!user.isAdmin() && !user.getId().equals(userId)) {
            throw new AccessDeniedException("You can only access your own orders");
        }
    }
}
