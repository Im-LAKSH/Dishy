package com.dishy.controller;

import com.dishy.config.DishyUserDetails;
import com.dishy.dto.MenuItemDto;
import com.dishy.service.MenuItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MenuItemController {

    private final MenuItemService menuItemService;

    @GetMapping("/restaurants/{restaurantId}/menu-items")
    public ResponseEntity<List<MenuItemDto>> getMenuItemsByRestaurant(@PathVariable Long restaurantId) {
        return ResponseEntity.ok(menuItemService.getMenuItemsByRestaurantId(restaurantId));
    }

    @PostMapping("/restaurants/{restaurantId}/menu-items")
    public ResponseEntity<MenuItemDto> createMenuItem(
            @PathVariable Long restaurantId,
            @Valid @RequestBody MenuItemDto menuItemDto,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        MenuItemDto createdItem = menuItemService.createMenuItem(restaurantId, menuItemDto, currentUser);
        return new ResponseEntity<>(createdItem, HttpStatus.CREATED);
    }

    @GetMapping("/menu-items/{id}")
    public ResponseEntity<MenuItemDto> getMenuItemById(@PathVariable Long id) {
        return ResponseEntity.ok(menuItemService.getMenuItemById(id));
    }

    @PutMapping("/menu-items/{id}")
    public ResponseEntity<MenuItemDto> updateMenuItem(
            @PathVariable Long id,
            @RequestBody MenuItemDto menuItemDto,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        return ResponseEntity.ok(menuItemService.updateMenuItem(id, menuItemDto, currentUser));
    }

    @DeleteMapping("/menu-items/{id}")
    public ResponseEntity<Void> deleteMenuItem(
            @PathVariable Long id,
            @AuthenticationPrincipal DishyUserDetails currentUser) {
        menuItemService.deleteMenuItem(id, currentUser);
        return ResponseEntity.noContent().build();
    }
}
