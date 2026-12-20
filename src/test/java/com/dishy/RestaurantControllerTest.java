package com.dishy;

import com.dishy.config.DishyUserDetails;
import com.dishy.config.SecurityConfig;
import com.dishy.controller.RestaurantController;
import com.dishy.dto.RestaurantDto;
import com.dishy.entity.User;
import com.dishy.exception.ResourceNotFoundException;
import com.dishy.service.RestaurantService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RestaurantController.class)
@Import(SecurityConfig.class)
class RestaurantControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RestaurantService restaurantService;

    private DishyUserDetails principal(Long id, String role) {
        return new DishyUserDetails(User.builder().id(id).email("u" + id + "@dishy.com").password("pw").role(role).name("User " + id).build());
    }

    @Test
    void shouldGetAllRestaurants() throws Exception {
        RestaurantDto dto = RestaurantDto.builder()
                .id(1L)
                .name("Test Bistro")
                .cuisine("Italian")
                .address("123 Main St")
                .build();

        when(restaurantService.getAllRestaurants()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/restaurants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(1))
                .andExpect(jsonPath("$[0].name").value("Test Bistro"));
    }

    @Test
    void shouldGetRestaurantById() throws Exception {
        RestaurantDto dto = RestaurantDto.builder()
                .id(1L)
                .name("Test Bistro")
                .cuisine("Italian")
                .address("123 Main St")
                .build();

        when(restaurantService.getRestaurantById(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/restaurants/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Bistro"))
                .andExpect(jsonPath("$.cuisine").value("Italian"));
    }

    @Test
    void shouldReturn404WhenRestaurantNotFound() throws Exception {
        when(restaurantService.getRestaurantById(99L))
                .thenThrow(new ResourceNotFoundException("Restaurant not found with id: 99"));

        mockMvc.perform(get("/api/restaurants/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldCreateRestaurantAsOwner() throws Exception {
        RestaurantDto inputDto = RestaurantDto.builder()
                .name("New Diner")
                .cuisine("American")
                .address("456 Elm St")
                .build();

        RestaurantDto savedDto = RestaurantDto.builder()
                .id(2L)
                .name("New Diner")
                .cuisine("American")
                .address("456 Elm St")
                .ownerId(10L)
                .build();

        when(restaurantService.createRestaurant(any(RestaurantDto.class), any(DishyUserDetails.class))).thenReturn(savedDto);

        mockMvc.perform(post("/api/restaurants")
                        .with(csrf())
                        .with(user(principal(10L, "RESTAURANT_OWNER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inputDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.name").value("New Diner"));
    }

    @Test
    void shouldForbidCustomerCreatingRestaurant() throws Exception {
        RestaurantDto inputDto = RestaurantDto.builder()
                .name("Sneaky Diner")
                .cuisine("American")
                .build();

        mockMvc.perform(post("/api/restaurants")
                        .with(csrf())
                        .with(user(principal(5L, "CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inputDto)))
                .andExpect(status().isForbidden());
    }
}
