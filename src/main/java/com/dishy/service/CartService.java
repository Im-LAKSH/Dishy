package com.dishy.service;

import com.dishy.dto.AddToCartRequest;
import com.dishy.dto.CartDto;
import com.dishy.dto.CartItemDto;
import com.dishy.dto.UpdateCartItemRequest;
import com.dishy.entity.Cart;
import com.dishy.entity.CartItem;
import com.dishy.entity.MenuItem;
import com.dishy.entity.Restaurant;
import com.dishy.entity.User;
import com.dishy.exception.ResourceNotFoundException;
import com.dishy.repository.CartItemRepository;
import com.dishy.repository.CartRepository;
import com.dishy.repository.MenuItemRepository;
import com.dishy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final MenuItemRepository menuItemRepository;

    @Transactional
    public CartDto getCartByUserId(Long userId) {
        Cart cart = getOrCreateCartEntity(userId);
        return mapToDto(cart);
    }

    @Transactional
    public CartDto addItemToCart(Long userId, AddToCartRequest request) {
        Cart cart = getOrCreateCartEntity(userId);

        MenuItem menuItem = menuItemRepository.findById(request.getMenuItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found with id: " + request.getMenuItemId()));

        int quantityToAdd = (request.getQuantity() != null && request.getQuantity() > 0) ? request.getQuantity() : 1;

        // Single-restaurant cart rule: clear items from another restaurant before adding the new item.
        if (!cart.getItems().isEmpty()) {
            Long existingRestaurantId = cart.getItems().get(0).getMenuItem().getRestaurant().getId();
            Long newRestaurantId = menuItem.getRestaurant().getId();
            if (!existingRestaurantId.equals(newRestaurantId)) {
                cart.getItems().clear();
            }
        }

        Optional<CartItem> existingItemOpt = cart.getItems().stream()
                .filter(item -> item.getMenuItem().getId().equals(menuItem.getId()))
                .findFirst();

        if (existingItemOpt.isPresent()) {
            CartItem existingItem = existingItemOpt.get();
            existingItem.setQuantity(existingItem.getQuantity() + quantityToAdd);
        } else {
            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .menuItem(menuItem)
                    .quantity(quantityToAdd)
                    .build();
            cart.getItems().add(newItem);
        }

        Cart savedCart = cartRepository.save(cart);
        return mapToDto(savedCart);
    }

    @Transactional
    public CartDto updateItemQuantity(Long userId, Long cartItemId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateCartEntity(userId);

        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found with id: " + cartItemId));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new ResourceNotFoundException("Cart item does not belong to user's cart");
        }

        if (request.getQuantity() == null || request.getQuantity() <= 0) {
            cart.getItems().remove(item);
        } else {
            item.setQuantity(request.getQuantity());
        }

        Cart savedCart = cartRepository.save(cart);
        return mapToDto(savedCart);
    }

    @Transactional
    public CartDto removeItemFromCart(Long userId, Long cartItemId) {
        Cart cart = getOrCreateCartEntity(userId);

        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found with id: " + cartItemId));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new ResourceNotFoundException("Cart item does not belong to user's cart");
        }

        cart.getItems().remove(item);
        Cart savedCart = cartRepository.save(cart);
        return mapToDto(savedCart);
    }

    @Transactional
    public void clearCart(Long userId) {
        Cart cart = getOrCreateCartEntity(userId);
        cart.getItems().clear();
        cartRepository.save(cart);
    }

    public Cart getOrCreateCartEntity(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        return cartRepository.findByUserId(userId)
                .orElseGet(() -> cartRepository.save(Cart.builder().user(user).items(new ArrayList<>()).build()));
    }

    public CartDto mapToDto(Cart cart) {
        List<CartItemDto> itemDtos = cart.getItems().stream()
                .map(this::mapItemToDto)
                .collect(Collectors.toList());

        BigDecimal total = itemDtos.stream()
                .map(CartItemDto::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Long restaurantId = null;
        String restaurantName = null;
        if (!cart.getItems().isEmpty() && cart.getItems().get(0).getMenuItem() != null) {
            Restaurant restaurant = cart.getItems().get(0).getMenuItem().getRestaurant();
            if (restaurant != null) {
                restaurantId = restaurant.getId();
                restaurantName = restaurant.getName();
            }
        }

        return CartDto.builder()
                .id(cart.getId())
                .userId(cart.getUser().getId())
                .restaurantId(restaurantId)
                .restaurantName(restaurantName)
                .items(itemDtos)
                .total(total)
                .build();
    }

    public CartItemDto mapItemToDto(CartItem item) {
        BigDecimal price = item.getMenuItem() != null ? item.getMenuItem().getPrice() : BigDecimal.ZERO;
        BigDecimal subtotal = price.multiply(BigDecimal.valueOf(item.getQuantity() != null ? item.getQuantity() : 0));

        return CartItemDto.builder()
                .id(item.getId())
                .menuItemId(item.getMenuItem() != null ? item.getMenuItem().getId() : null)
                .menuItemName(item.getMenuItem() != null ? item.getMenuItem().getName() : "")
                .price(price)
                .quantity(item.getQuantity())
                .subtotal(subtotal)
                .build();
    }
}
