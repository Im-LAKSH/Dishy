package com.dishy;

import com.dishy.config.DishyUserDetails;
import com.dishy.config.SecurityConfig;
import com.dishy.controller.AuthController;
import com.dishy.dto.LoginRequest;
import com.dishy.dto.RegisterRequest;
import com.dishy.dto.UserDto;
import com.dishy.entity.User;
import com.dishy.service.UserService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    private DishyUserDetails customerPrincipal() {
        return new DishyUserDetails(User.builder()
                .id(1L)
                .name("Alex Johnson")
                .email("alex@example.com")
                .password("hashed")
                .role("CUSTOMER")
                .build());
    }

    @Test
    void shouldReturn401OnMeWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void shouldReturnCurrentUserOnMeWhenLoggedIn() throws Exception {
        UserDto dto = UserDto.builder().id(1L).name("Alex Johnson").email("alex@example.com").role("CUSTOMER").build();
        when(userService.getUserById(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/auth/me").with(user(customerPrincipal())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void shouldRegisterCustomerAndStartSession() throws Exception {
        RegisterRequest req = RegisterRequest.builder()
                .name("Maya Patel")
                .email("maya@example.com")
                .password("secret123")
                .address("12 Elm St")
                .build();

        UserDto created = UserDto.builder()
                .id(7L)
                .name("Maya Patel")
                .email("maya@example.com")
                .role("CUSTOMER")
                .build();

        DishyUserDetails principal = new DishyUserDetails(User.builder()
                .id(7L).name("Maya Patel").email("maya@example.com").password("hashed").role("CUSTOMER").build());
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        when(userService.normalizeEmail("maya@example.com")).thenReturn("maya@example.com");
        when(userService.registerCustomer(any(RegisterRequest.class))).thenReturn(created);
        when(authenticationManager.authenticate(any())).thenReturn(auth);

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void shouldRejectInvalidLoginCredentials() throws Exception {
        LoginRequest req = LoginRequest.builder()
                .email("alex@example.com")
                .password("wrongpass")
                .build();

        when(userService.normalizeEmail("alex@example.com")).thenReturn("alex@example.com");
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void shouldLogoutSuccessfully() throws Exception {
        mockMvc.perform(post("/api/auth/logout").with(csrf()).with(user(customerPrincipal())))
                .andExpect(status().isNoContent());
    }
}
