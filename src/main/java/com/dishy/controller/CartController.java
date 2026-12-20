package com.dishy.controller;

import com.dishy.config.DishyUserDetails;
import com.dishy.dto.AddToCartRequest;
import com.dishy.dto.CartDto;
import com.dishy.dto.UpdateCartItemRequest;
import com.dishy.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/carts")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping("/me")
    public ResponseEntity<CartDto> getMyCart(@AuthenticationPrincipal DishyUserDetails currentUser) {
        return ResponseEntity.ok(cartService.getCartByUserId(requireUser(currentUser).getId()));
    }

    @PostMapping("/me/items")
    public ResponseEntity<CartDto> addItemToMyCart(
            @AuthenticationPrincipal DishyUserDetails currentUser,
            @Valid @RequestBody AddToCartRequest request) {
        return ResponseEntity.ok(cartService.addItemToCart(requireUser(currentUser).getId(), request));
    }

    @PutMapping("/me/items/{cartItemId}")
    public ResponseEntity<CartDto> updateMyCartItem(
            @AuthenticationPrincipal DishyUserDetails currentUser,
            @PathVariable Long cartItemId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        return ResponseEntity.ok(cartService.updateItemQuantity(requireUser(currentUser).getId(), cartItemId, request));
    }

    @DeleteMapping("/me/items/{cartItemId}")
    public ResponseEntity<CartDto> removeMyCartItem(
            @AuthenticationPrincipal DishyUserDetails currentUser,
            @PathVariable Long cartItemId) {
        return ResponseEntity.ok(cartService.removeItemFromCart(requireUser(currentUser).getId(), cartItemId));
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> clearMyCart(@AuthenticationPrincipal DishyUserDetails currentUser) {
        cartService.clearCart(requireUser(currentUser).getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<CartDto> getCartByUserId(
            @PathVariable Long userId,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        verifySameUserOrAdmin(userId, currentUser);
        return ResponseEntity.ok(cartService.getCartByUserId(userId));
    }

    @PostMapping("/user/{userId}/items")
    public ResponseEntity<CartDto> addItemToCart(
            @PathVariable Long userId,
            @Valid @RequestBody AddToCartRequest request,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        verifySameUserOrAdmin(userId, currentUser);
        return ResponseEntity.ok(cartService.addItemToCart(userId, request));
    }

    @PutMapping("/user/{userId}/items/{cartItemId}")
    public ResponseEntity<CartDto> updateItemQuantity(
            @PathVariable Long userId,
            @PathVariable Long cartItemId,
            @Valid @RequestBody UpdateCartItemRequest request,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        verifySameUserOrAdmin(userId, currentUser);
        return ResponseEntity.ok(cartService.updateItemQuantity(userId, cartItemId, request));
    }

    @DeleteMapping("/user/{userId}/items/{cartItemId}")
    public ResponseEntity<CartDto> removeItemFromCart(
            @PathVariable Long userId,
            @PathVariable Long cartItemId,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        verifySameUserOrAdmin(userId, currentUser);
        return ResponseEntity.ok(cartService.removeItemFromCart(userId, cartItemId));
    }

    @DeleteMapping("/user/{userId}")
    public ResponseEntity<Void> clearCart(
            @PathVariable Long userId,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        verifySameUserOrAdmin(userId, currentUser);
        cartService.clearCart(userId);
        return ResponseEntity.noContent().build();
    }

    private DishyUserDetails requireUser(DishyUserDetails currentUser) {
        if (currentUser == null) {
            throw new AccessDeniedException("Please sign in to access your cart");
        }
        return currentUser;
    }

    private void verifySameUserOrAdmin(Long userId, DishyUserDetails currentUser) {
        DishyUserDetails user = requireUser(currentUser);
        if (!user.isAdmin() && !user.getId().equals(userId)) {
            throw new AccessDeniedException("You can only access your own cart");
        }
    }
}
