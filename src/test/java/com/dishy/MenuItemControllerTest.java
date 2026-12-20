package com.dishy;

import com.dishy.config.DishyUserDetails;
import com.dishy.config.SecurityConfig;
import com.dishy.controller.MenuItemController;
import com.dishy.dto.MenuItemDto;
import com.dishy.entity.User;
import com.dishy.service.MenuItemService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MenuItemController.class)
@Import(SecurityConfig.class)
class MenuItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MenuItemService menuItemService;

    private DishyUserDetails owner() {
        return new DishyUserDetails(User.builder().id(10L).email("owner@dishy.com").password("pw").role("RESTAURANT_OWNER").name("Owner").build());
    }

    private DishyUserDetails customer() {
        return new DishyUserDetails(User.builder().id(5L).email("cust@dishy.com").password("pw").role("CUSTOMER").name("Customer").build());
    }

    @Test
    void shouldGetMenuItemsByRestaurant() throws Exception {
        MenuItemDto dto = MenuItemDto.builder()
                .id(10L)
                .restaurantId(1L)
                .name("Margherita Pizza")
                .price(new BigDecimal("12.99"))
                .available(true)
                .build();

        when(menuItemService.getMenuItemsByRestaurantId(1L)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/restaurants/1/menu-items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(1))
                .andExpect(jsonPath("$[0].name").value("Margherita Pizza"))
                .andExpect(jsonPath("$[0].price").value(12.99));
    }

    @Test
    void shouldCreateMenuItemAsOwner() throws Exception {
        MenuItemDto inputDto = MenuItemDto.builder()
                .name("Pasta Carbonara")
                .price(new BigDecimal("14.50"))
                .build();

        MenuItemDto createdDto = MenuItemDto.builder()
                .id(11L)
                .restaurantId(1L)
                .name("Pasta Carbonara")
                .price(new BigDecimal("14.50"))
                .available(true)
                .build();

        when(menuItemService.createMenuItem(eq(1L), any(MenuItemDto.class), any(DishyUserDetails.class))).thenReturn(createdDto);

        mockMvc.perform(post("/api/restaurants/1/menu-items")
                        .with(csrf())
                        .with(user(owner()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inputDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.name").value("Pasta Carbonara"));
    }

    @Test
    void shouldForbidCustomerAddingMenuItem() throws Exception {
        MenuItemDto inputDto = MenuItemDto.builder()
                .name("Free Pizza")
                .price(new BigDecimal("0.01"))
                .build();

        mockMvc.perform(post("/api/restaurants/1/menu-items")
                        .with(csrf())
                        .with(user(customer()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inputDto)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldGetMenuItemById() throws Exception {
        MenuItemDto dto = MenuItemDto.builder()
                .id(10L)
                .restaurantId(1L)
                .name("Margherita Pizza")
                .price(new BigDecimal("12.99"))
                .build();

        when(menuItemService.getMenuItemById(10L)).thenReturn(dto);

        mockMvc.perform(get("/api/menu-items/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Margherita Pizza"));
    }

    @Test
    void shouldUpdateMenuItemAsOwner() throws Exception {
        MenuItemDto updateDto = MenuItemDto.builder()
                .name("Updated Pizza")
                .price(new BigDecimal("15.99"))
                .build();

        MenuItemDto updatedResult = MenuItemDto.builder()
                .id(10L)
                .restaurantId(1L)
                .name("Updated Pizza")
                .price(new BigDecimal("15.99"))
                .available(true)
                .build();

        when(menuItemService.updateMenuItem(eq(10L), any(MenuItemDto.class), any(DishyUserDetails.class))).thenReturn(updatedResult);

        mockMvc.perform(put("/api/menu-items/10")
                        .with(csrf())
                        .with(user(owner()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Pizza"))
                .andExpect(jsonPath("$.price").value(15.99));
    }

    @Test
    void shouldDeleteMenuItemAsOwner() throws Exception {
        doNothing().when(menuItemService).deleteMenuItem(eq(10L), any(DishyUserDetails.class));

        mockMvc.perform(delete("/api/menu-items/10").with(csrf()).with(user(owner())))
                .andExpect(status().isNoContent());
    }
}
