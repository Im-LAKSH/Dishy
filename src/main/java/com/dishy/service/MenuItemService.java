package com.dishy.service;

import com.dishy.config.DishyUserDetails;
import com.dishy.dto.MenuItemDto;
import com.dishy.entity.MenuItem;
import com.dishy.entity.Restaurant;
import com.dishy.exception.ResourceNotFoundException;
import com.dishy.repository.MenuItemRepository;
import com.dishy.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MenuItemService {

    private final MenuItemRepository menuItemRepository;
    private final RestaurantRepository restaurantRepository;

    @Transactional(readOnly = true)
    public List<MenuItemDto> getMenuItemsByRestaurantId(Long restaurantId) {
        if (!restaurantRepository.existsById(restaurantId)) {
            throw new ResourceNotFoundException("Restaurant not found with id: " + restaurantId);
        }
        return menuItemRepository.findByRestaurantId(restaurantId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public MenuItemDto getMenuItemById(Long id) {
        MenuItem menuItem = menuItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found with id: " + id));
        return mapToDto(menuItem);
    }

    @Transactional
    public MenuItemDto createMenuItem(Long restaurantId, MenuItemDto dto, DishyUserDetails currentUser) {
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found with id: " + restaurantId));
        verifyCanManageRestaurant(restaurant, currentUser);

        MenuItem menuItem = mapToEntity(dto);
        menuItem.setRestaurant(restaurant);
        MenuItem savedItem = menuItemRepository.save(menuItem);
        return mapToDto(savedItem);
    }

    @Transactional
    public MenuItemDto updateMenuItem(Long id, MenuItemDto dto, DishyUserDetails currentUser) {
        MenuItem existingItem = menuItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found with id: " + id));
        verifyCanManageRestaurant(existingItem.getRestaurant(), currentUser);

        if (dto.getName() != null) existingItem.setName(dto.getName());
        if (dto.getDescription() != null) existingItem.setDescription(dto.getDescription());
        if (dto.getPrice() != null) existingItem.setPrice(dto.getPrice());
        if (dto.getImageUrl() != null) existingItem.setImageUrl(dto.getImageUrl());
        if (dto.getCategory() != null) existingItem.setCategory(dto.getCategory());
        if (dto.getIsVegetarian() != null) existingItem.setVegetarian(dto.getIsVegetarian());
        if (dto.getAvailable() != null) existingItem.setAvailable(dto.getAvailable());

        MenuItem updatedItem = menuItemRepository.save(existingItem);
        return mapToDto(updatedItem);
    }

    @Transactional
    public void deleteMenuItem(Long id, DishyUserDetails currentUser) {
        MenuItem existingItem = menuItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found with id: " + id));
        verifyCanManageRestaurant(existingItem.getRestaurant(), currentUser);
        menuItemRepository.delete(existingItem);
    }

    private void verifyCanManageRestaurant(Restaurant restaurant, DishyUserDetails currentUser) {
        if (currentUser == null) {
            throw new AccessDeniedException("Please sign in to manage menus");
        }
        if (currentUser.isAdmin()) {
            return;
        }
        if (!"RESTAURANT_OWNER".equals(currentUser.getRole())) {
            throw new AccessDeniedException("Only restaurant owners or admins can manage menu items");
        }
        if (restaurant == null || restaurant.getOwner() == null || !restaurant.getOwner().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You can only manage menus for restaurants you own");
        }
    }

    public MenuItemDto mapToDto(MenuItem menuItem) {
        return MenuItemDto.builder()
                .id(menuItem.getId())
                .restaurantId(menuItem.getRestaurant() != null ? menuItem.getRestaurant().getId() : null)
                .name(menuItem.getName())
                .description(menuItem.getDescription())
                .price(menuItem.getPrice())
                .imageUrl(menuItem.getImageUrl())
                .category(menuItem.getCategory() != null ? menuItem.getCategory() : "Mains")
                .isVegetarian(menuItem.isVegetarian())
                .available(menuItem.isAvailable())
                .build();
    }

    public MenuItem mapToEntity(MenuItemDto dto) {
        return MenuItem.builder()
                .id(dto.getId())
                .name(dto.getName())
                .description(dto.getDescription())
                .price(dto.getPrice())
                .imageUrl(dto.getImageUrl())
                .category(dto.getCategory() != null ? dto.getCategory() : "Mains")
                .isVegetarian(dto.getIsVegetarian() != null ? dto.getIsVegetarian() : false)
                .available(dto.getAvailable() != null ? dto.getAvailable() : true)
                .build();
    }
}
