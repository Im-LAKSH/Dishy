package com.dishy.service;

import com.dishy.config.DishyUserDetails;
import com.dishy.dto.RestaurantDto;
import com.dishy.entity.Restaurant;
import com.dishy.entity.User;
import com.dishy.exception.ResourceNotFoundException;
import com.dishy.repository.RestaurantRepository;
import com.dishy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<RestaurantDto> getAllRestaurants() {
        return restaurantRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RestaurantDto getRestaurantById(Long id) {
        Restaurant restaurant = restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found with id: " + id));
        return mapToDto(restaurant);
    }

    @Transactional
    public RestaurantDto createRestaurant(RestaurantDto dto, DishyUserDetails currentUser) {
        Restaurant restaurant = mapToEntity(dto);
        if (currentUser != null) {
            User owner = userRepository.findById(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + currentUser.getId()));
            restaurant.setOwner(owner);
        }
        Restaurant savedRestaurant = restaurantRepository.save(restaurant);
        return mapToDto(savedRestaurant);
    }

    public RestaurantDto mapToDto(Restaurant restaurant) {
        return RestaurantDto.builder()
                .id(restaurant.getId())
                .name(restaurant.getName())
                .description(restaurant.getDescription())
                .cuisine(restaurant.getCuisine())
                .address(restaurant.getAddress())
                .imageUrl(restaurant.getImageUrl())
                .ownerId(restaurant.getOwner() != null ? restaurant.getOwner().getId() : null)
                .ownerName(restaurant.getOwner() != null ? restaurant.getOwner().getName() : null)
                .build();
    }

    public Restaurant mapToEntity(RestaurantDto dto) {
        return Restaurant.builder()
                .id(dto.getId())
                .name(dto.getName())
                .description(dto.getDescription())
                .cuisine(dto.getCuisine())
                .address(dto.getAddress())
                .imageUrl(dto.getImageUrl())
                .build();
    }
}
