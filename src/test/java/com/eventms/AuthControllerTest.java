package com.eventms;

import com.eventms.config.SecurityConfig;
import com.eventms.controller.AuthController;
import com.eventms.entity.User;
import com.eventms.entity.enums.Role;
import com.eventms.repository.UserRepository;
import com.eventms.service.CustomUserDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Optional;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, CustomUserDetailsService.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserRepository userRepository;

    private User adminUser;

    @BeforeEach
    void setUp() {
        adminUser = new User(
            "Event Admin",
            "admin@eventms.local",
            passwordEncoder.encode("StrongPass@123"),
            Role.ROLE_ADMIN
        );
        ReflectionTestUtils.setField(adminUser, "id", 1L);
        when(userRepository.findByEmailIgnoreCase("admin@eventms.local"))
            .thenReturn(Optional.of(adminUser));
    }

    @Test
    void loginWithValidCredentialsCreatesSessionAndHidesPassword() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@eventms.local\",\"password\":\"StrongPass@123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("admin@eventms.local"))
            .andExpect(jsonPath("$.role").value("ROLE_ADMIN"))
            .andExpect(content().string(not(containsString("StrongPass@123"))))
            .andExpect(content().string(not(containsString("password"))))
            .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(get("/api/auth/me").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("admin@eventms.local"));

        mockMvc.perform(post("/api/auth/logout").with(csrf()).session(session))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").session(session))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithInvalidCredentialsReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@eventms.local\",\"password\":\"WrongPassword\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void loginWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@eventms.local\",\"password\":\"StrongPass@123\"}"))
            .andExpect(status().isForbidden());
    }
}

