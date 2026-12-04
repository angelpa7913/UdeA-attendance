package com.attendance.session.infrastructure.web;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.hamcrest.Matchers;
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

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.identity.api.Role;
import com.attendance.identity.infrastructure.security.DomainRestrictedOidcUserService;
import com.attendance.identity.infrastructure.security.LoginFailureHandler;
import com.attendance.identity.infrastructure.security.SecurityConfig;
import com.attendance.session.api.CloseSessionUseCase;
import com.attendance.session.api.GetCurrentTokenUseCase;
import com.attendance.session.api.StartSessionResult;
import com.attendance.session.api.StartSessionUseCase;
import com.attendance.session.infrastructure.config.QrProperties;
import com.attendance.session.infrastructure.config.SessionConfig;
import com.attendance.session.infrastructure.config.SessionProperties;
import com.attendance.session.infrastructure.qr.QrImageRenderer;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios web de {@code SessionController}: un instructor no puede abrir, proyectar ni cerrar una
 * sesión de un curso ajeno. También comprueba la cabecera {@code Content-Security-Policy}.
 */
@WebMvcTest(controllers = SessionController.class, properties = {
    "attendance.institution-name=Institución de prueba",
    "attendance.allowed-email-domains=example.com",
    "attendance.qr.window-seconds=20",
    "attendance.qr.tolerance-windows=1",
    "attendance.qr.login-grace-seconds=120",
    "attendance.qr.image-size=480",
    "attendance.session.max-duration-minutes=240"
})
@EnableConfigurationProperties({AttendanceProperties.class, QrProperties.class, SessionProperties.class})
@Import({SecurityConfig.class, LoginFailureHandler.class, SessionConfig.class})
class SessionControllerTest {

    private static final String EMAIL = "profe@example.com";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GetCurrentUserUseCase getCurrentUser;

    @MockitoBean
    private StartSessionUseCase startSession;

    @MockitoBean
    private GetCurrentTokenUseCase getCurrentToken;

    @MockitoBean
    private CloseSessionUseCase closeSession;

    @MockitoBean
    private QrImageRenderer qrImageRenderer;

    @MockitoBean
    private DomainRestrictedOidcUserService oidcUserService;

    @MockitoBean
    private ClientRegistrationRepository clientRegistrations;

    @Test
    void startingSessionOfAnotherInstructorsCourseIsForbidden() throws Exception {
        loggedIn();
        given(startSession.start(9L, EMAIL)).willReturn(new StartSessionResult.NotCourseOwner());
        mvc.perform(post("/instructor/sessions").param("courseId", "9").with(instructor()).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void startingOwnSessionRedirectsToProjection() throws Exception {
        loggedIn();
        given(startSession.start(9L, EMAIL)).willReturn(new StartSessionResult.Started(5L));
        mvc.perform(post("/instructor/sessions").param("courseId", "9").with(instructor()).with(csrf()))
                .andExpect(redirectedUrl("/instructor/sessions/5"));
    }

    @Test
    void foreignOrClosedSessionIsNotFound() throws Exception {
        loggedIn();
        given(getCurrentToken.currentToken(5L, EMAIL)).willReturn(Optional.empty());
        mvc.perform(get("/instructor/sessions/5").with(instructor())).andExpect(status().isNotFound());
        mvc.perform(get("/instructor/sessions/5/qr.png").with(instructor())).andExpect(status().isNotFound());
        mvc.perform(get("/instructor/sessions/5/token-info").with(instructor())).andExpect(status().isNotFound());
        verifyNoInteractions(qrImageRenderer);
    }

    @Test
    void closingForeignSessionIsNotFound() throws Exception {
        loggedIn();
        given(closeSession.close(5L, EMAIL)).willReturn(false);
        mvc.perform(post("/instructor/sessions/5/close").with(instructor()).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void responsesCarryContentSecurityPolicy() throws Exception {
        loggedIn();
        mvc.perform(get("/instructor/sessions/5").with(instructor()))
                .andExpect(header().string("Content-Security-Policy",
                        Matchers.allOf(Matchers.containsString("default-src 'self'"),
                                Matchers.containsString("frame-ancestors 'none'"))));
    }

    // SecurityConfig exige la authority que DomainRestrictedOidcUserService asigna al iniciar sesión.
    private static OidcLoginRequestPostProcessor instructor() {
        return oidcLogin().authorities(new SimpleGrantedAuthority("ROLE_INSTRUCTOR"));
    }

    private void loggedIn() {
        given(getCurrentUser.currentUser())
                .willReturn(Optional.of(new CurrentUser("subject-1", EMAIL, "Profe", Role.INSTRUCTOR)));
    }
}
