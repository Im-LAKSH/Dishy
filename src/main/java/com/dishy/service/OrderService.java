package com.dishy.service;

import com.dishy.config.DishyUserDetails;
import com.dishy.dto.CreateOrderRequest;
import com.dishy.dto.OrderDto;
import com.dishy.dto.OrderItemDto;
import com.dishy.entity.Cart;
import com.dishy.entity.CartItem;
import com.dishy.entity.Order;
import com.dishy.entity.OrderItem;
import com.dishy.entity.Restaurant;
import com.dishy.entity.User;
import com.dishy.exception.ResourceNotFoundException;
import com.dishy.repository.CartRepository;
import com.dishy.repository.OrderRepository;
import com.dishy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;

    @Transactional
    public OrderDto createOrderFromCart(Long userId, CreateOrderRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found for user id: " + userId));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new IllegalStateException("Cannot create order from an empty cart");
        }

        Restaurant restaurant = cart.getItems().get(0).getMenuItem().getRestaurant();

        String address = (request != null && request.getDeliveryAddress() != null && !request.getDeliveryAddress().isBlank())
                ? request.getDeliveryAddress().trim()
                : user.getAddress();

        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Delivery address is required");
        }

        String phone = (request != null && request.getContactPhone() != null && !request.getContactPhone().isBlank())
                ? request.getContactPhone().trim()
                : user.getPhone();

        String instructions = (request != null && request.getDeliveryInstructions() != null && !request.getDeliveryInstructions().isBlank())
                ? request.getDeliveryInstructions().trim()
                : null;

        Order order = Order.builder()
                .user(user)
                .restaurant(restaurant)
                .status("PLACED")
                .deliveryAddress(address)
                .contactPhone(phone)
                .deliveryInstructions(instructions)
                .createdAt(LocalDateTime.now())
                .items(new ArrayList<>())
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItem cartItem : cart.getItems()) {
            BigDecimal itemPrice = cartItem.getMenuItem().getPrice();
            BigDecimal subtotal = itemPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            totalAmount = totalAmount.add(subtotal);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .menuItem(cartItem.getMenuItem())
                    .quantity(cartItem.getQuantity())
                    .price(itemPrice)
                    .subtotal(subtotal)
                    .build();

            order.getItems().add(orderItem);
        }

        order.setTotalAmount(totalAmount);

        Order savedOrder = orderRepository.save(order);

        cart.getItems().clear();
        cartRepository.save(cart);

        return mapToDto(savedOrder);
    }

    @Transactional
    public OrderDto cancelOrder(Long id, DishyUserDetails currentUser) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
        verifyCanAccessOrder(order, currentUser);

        if ("CANCELLED".equals(order.getStatus())) {
            throw new IllegalStateException("Order is already cancelled");
        }

        order.setStatus("CANCELLED");
        Order savedOrder = orderRepository.save(order);
        return mapToDto(savedOrder);
    }

    @Transactional(readOnly = true)
    public OrderDto getOrderById(Long id, DishyUserDetails currentUser) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
        verifyCanAccessOrder(order, currentUser);
        return mapToDto(order);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getOrdersByUserId(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with id: " + userId);
        }
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private void verifyCanAccessOrder(Order order, DishyUserDetails currentUser) {
        if (currentUser == null) {
            throw new AccessDeniedException("Please sign in to access this order");
        }
        if (currentUser.isAdmin()) {
            return;
        }
        if (order.getUser() == null || !order.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have permission to access this order");
        }
    }

    public OrderDto mapToDto(Order order) {
        List<OrderItemDto> itemDtos = order.getItems().stream()
                .map(this::mapItemToDto)
                .collect(Collectors.toList());

        return OrderDto.builder()
                .id(order.getId())
                .userId(order.getUser() != null ? order.getUser().getId() : null)
                .restaurantId(order.getRestaurant() != null ? order.getRestaurant().getId() : null)
                .restaurantName(order.getRestaurant() != null ? order.getRestaurant().getName() : "")
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .deliveryAddress(order.getDeliveryAddress())
                .contactPhone(order.getContactPhone())
                .deliveryInstructions(order.getDeliveryInstructions())
                .createdAt(order.getCreatedAt())
                .items(itemDtos)
                .build();
    }

    public OrderItemDto mapItemToDto(OrderItem item) {
        return OrderItemDto.builder()
                .id(item.getId())
                .menuItemId(item.getMenuItem() != null ? item.getMenuItem().getId() : null)
                .menuItemName(item.getMenuItem() != null ? item.getMenuItem().getName() : "")
                .price(item.getPrice())
                .quantity(item.getQuantity())
                .subtotal(item.getSubtotal())
                .build();
    }
}
