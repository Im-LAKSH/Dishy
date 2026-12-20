package com.dishy.controller;

import com.dishy.config.DishyUserDetails;
import com.dishy.dto.OrderDto;
import com.dishy.dto.UserDto;
import com.dishy.service.OrderService;
import com.dishy.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<UserDto> createUser(@Valid @RequestBody UserDto userDto) {
        UserDto createdUser = userService.createUser(userDto);
        return new ResponseEntity<>(createdUser, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(
            @PathVariable Long id,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        verifySameUserOrAdmin(id, currentUser);
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @GetMapping
    public ResponseEntity<List<UserDto>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{id}/orders")
    public ResponseEntity<List<OrderDto>> getUserOrders(
            @PathVariable Long id,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        verifySameUserOrAdmin(id, currentUser);
        return ResponseEntity.ok(orderService.getOrdersByUserId(id));
    }

    private void verifySameUserOrAdmin(Long userId, DishyUserDetails currentUser) {
        if (currentUser == null) {
            throw new AccessDeniedException("Please sign in to continue");
        }
        if (!currentUser.isAdmin() && !currentUser.getId().equals(userId)) {
            throw new AccessDeniedException("You can only access your own account");
        }
    }
}
