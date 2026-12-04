package com.attendance.attendance.infrastructure.web;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.attendance.attendance.api.CountAttendeesUseCase;
import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.identity.api.Role;
import com.attendance.identity.infrastructure.security.DomainRestrictedOidcUserService;
import com.attendance.identity.infrastructure.security.LoginFailureHandler;
import com.attendance.identity.infrastructure.security.SecurityConfig;
import com.attendance.session.api.CheckSessionOwnershipUseCase;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios web de {@code AttendeeCountController}: solo el instructor dueño de la sesión ve el contador.
 */
@WebMvcTest(controllers = AttendeeCountController.class, properties = {
    "attendance.institution-name=Institución de prueba",
    "attendance.allowed-email-domains=example.com"
})
@EnableConfigurationProperties(AttendanceProperties.class)
@Import({SecurityConfig.class, LoginFailureHandler.class})
class AttendeeCountControllerTest {

    private static final String EMAIL = "profe@example.com";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GetCurrentUserUseCase getCurrentUser;

    @MockitoBean
    private CheckSessionOwnershipUseCase sessionOwnership;

    @MockitoBean
    private CountAttendeesUseCase countAttendees;

    @MockitoBean
    private DomainRestrictedOidcUserService oidcUserService;

    @MockitoBean
    private ClientRegistrationRepository clientRegistrations;

    @BeforeEach
    void loggedIn() {
        given(getCurrentUser.currentUser())
                .willReturn(Optional.of(new CurrentUser("subject-1", EMAIL, "Profe", Role.INSTRUCTOR)));
    }

    @Test
    void ownerSeesCountWithoutCaching() throws Exception {
        given(sessionOwnership.isOwner(5L, EMAIL)).willReturn(true);
        given(countAttendees.countBySession(5L)).willReturn(3L);

        mvc.perform(get("/instructor/sessions/5/count").with(instructor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(3))
                .andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test
    void foreignSessionIsNotFound() throws Exception {
        given(sessionOwnership.isOwner(5L, EMAIL)).willReturn(false);

        mvc.perform(get("/instructor/sessions/5/count").with(instructor())).andExpect(status().isNotFound());
        verifyNoInteractions(countAttendees);
    }

    @Test
    void participantCannotSeeCount() throws Exception {
        mvc.perform(get("/instructor/sessions/5/count").with(oidcLogin())).andExpect(status().isForbidden());
        verifyNoInteractions(sessionOwnership, countAttendees);
    }

    // SecurityConfig exige la authority que DomainRestrictedOidcUserService asigna al iniciar sesión.
    private static OidcLoginRequestPostProcessor instructor() {
        return oidcLogin().authorities(new SimpleGrantedAuthority("ROLE_INSTRUCTOR"));
    }
}
