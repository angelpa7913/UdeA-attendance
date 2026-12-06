package com.attendance.identity.infrastructure.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.identity.api.Role;
import com.attendance.identity.infrastructure.security.DomainRestrictedOidcUserService;
import com.attendance.identity.infrastructure.security.LoginFailureHandler;
import com.attendance.identity.infrastructure.security.SecurityConfig;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Verifica que la portada se renderiza con el nombre de la institución y muestra lo correcto
 * según el usuario: anónimo, instructor o participante.
 *
 * <h2>Por qué una prueba web</h2>
 * El fallo original (h1 vacío) solo aparecía al renderizar la vista: la página de bienvenida
 * automática de Spring Boot se saltaba el {@code @ControllerAdvice}. Una prueba unitaria del
 * controlador no lo habría detectado.
 */
@WebMvcTest(controllers = HomeController.class, properties = {
    "attendance.institution-name=Institución de prueba",
    "attendance.allowed-email-domains=example.com",
    "attendance.qr.window-seconds=20",
    "attendance.qr.tolerance-windows=1",
    "attendance.qr.login-grace-seconds=120",
    "attendance.qr.image-size=480",
    "attendance.session.max-duration-minutes=240"
})
// El @ConfigurationPropertiesScan de la aplicación no aplica en pruebas slice: se registra aquí.
@EnableConfigurationProperties(AttendanceProperties.class)
// Las pruebas slice no cargan clases @Configuration: se importa la seguridad real de la app.
@Import({SecurityConfig.class, LoginFailureHandler.class})
class HomeControllerTest {

    private static final String INSTITUTION = "Institución de prueba";
    // Se buscan atributos y etiquetas, no textos sueltos: el comentario de cabecera de index.html
    // también llega en la respuesta y menciona estas mismas rutas.
    private static final String LOGIN_LINK = "href=\"/oauth2/authorization/oidc\"";
    private static final String COURSES_LINK = "href=\"/instructor/courses\"";
    private static final String SCAN_HINT = ">Escanea el QR";
    private static final String LOGOUT_ACTION = "action=\"/logout\"";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GetCurrentUserUseCase getCurrentUser;

    @MockitoBean
    private DomainRestrictedOidcUserService oidcUserService;

    @MockitoBean
    private ClientRegistrationRepository clientRegistrations;

    @Test
    void anonymousUserSeesInstitutionAndLoginButton() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.empty());

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(INSTITUTION)))
                .andExpect(content().string(containsString(LOGIN_LINK)))
                .andExpect(content().string(not(containsString(LOGOUT_ACTION))));
    }

    @Test
    void anonymousUserSeesAllowedDomainsWithoutLoginError() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.empty());

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("@example.com")))
                .andExpect(content().string(not(containsString("role=\"alert\""))));
    }

    @Test
    void instructorSeesLinkToCoursesAndLogout() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.of(user(Role.INSTRUCTOR)));

        mvc.perform(get("/").with(oidcLogin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(COURSES_LINK)))
                .andExpect(content().string(containsString(LOGOUT_ACTION)))
                .andExpect(content().string(not(containsString(SCAN_HINT))))
                .andExpect(content().string(not(containsString(LOGIN_LINK))));
    }

    @Test
    void participantSeesScanHintWithoutCoursesLink() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.of(user(Role.PARTICIPANT)));

        mvc.perform(get("/").with(oidcLogin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(SCAN_HINT)))
                .andExpect(content().string(not(containsString(COURSES_LINK))));
    }

    // --- Login fallido (LoginFailureHandler redirige a /?loginError=...) ---

    @Test
    void rejectedDomainExplainsWhyAndListsAllowedDomains() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.empty());

        mvc.perform(get("/").param("loginError", "email_domain_not_allowed"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("no pertenece a la institución")))
                .andExpect(content().string(containsString("@example.com")))
                .andExpect(content().string(containsString(LOGIN_LINK)));
    }

    @Test
    void unknownLoginErrorShowsGenericMessageWithoutEchoingIt() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.empty());
        final String injected = "<script>alert(1)</script>";

        mvc.perform(get("/").param("loginError", injected))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No se pudo iniciar sesión")))
                .andExpect(content().string(not(containsString(injected))))
                .andExpect(content().string(not(containsString("alert(1)"))));
    }

    @Test
    void loginAsksProviderToShowAccountChooser() throws Exception {
        given(clientRegistrations.findByRegistrationId("oidc")).willReturn(registration());

        mvc.perform(get("/oauth2/authorization/oidc"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("prompt=select_account")));
    }

    private static ClientRegistration registration() {
        return ClientRegistration.withRegistrationId("oidc")
                .clientId("client-id")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "email")
                .authorizationUri("https://idp.example.com/authorize")
                .tokenUri("https://idp.example.com/token")
                .build();
    }

    private static CurrentUser user(Role role) {
        return new CurrentUser("subject-1", "ana@example.com", "Ana Prueba", role);
    }
}
