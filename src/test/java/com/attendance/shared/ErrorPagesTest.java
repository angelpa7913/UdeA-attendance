package com.attendance.shared;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.WebProperties;
import org.springframework.boot.autoconfigure.web.servlet.error.DefaultErrorViewResolver;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.identity.api.Role;
import com.attendance.identity.infrastructure.security.DomainRestrictedOidcUserService;
import com.attendance.identity.infrastructure.security.LoginFailureHandler;
import com.attendance.identity.infrastructure.security.SecurityConfig;
import com.attendance.identity.infrastructure.web.HomeController;
import com.attendance.shared.config.AttendanceProperties;

import jakarta.servlet.RequestDispatcher;

/**
 * <h2>Propósito</h2>
 * Verifica que los errores se muestran con las páginas propias (templates/error/403.html, 404.html y
 * error.html), con el nombre de la institución y sin detalles técnicos.
 *
 * <h2>Cómo</h2>
 * MockMvc no reenvía a {@code /error} por sí solo, así que se simula lo que hace el contenedor:
 * llamar a {@code /error} con el código en el atributo estándar {@code jakarta.servlet.error.status_code}.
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
@EnableConfigurationProperties(AttendanceProperties.class)
@Import({SecurityConfig.class, LoginFailureHandler.class, ErrorPagesTest.ErrorViews.class})
class ErrorPagesTest {

    private static final String INSTITUTION = "Institución de prueba";
    private static final String WHITELABEL = "Whitelabel Error Page";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GetCurrentUserUseCase getCurrentUser;

    @MockitoBean
    private DomainRestrictedOidcUserService oidcUserService;

    @MockitoBean
    private ClientRegistrationRepository clientRegistrations;

    // Encabezado común (fragments/layout.html): quien llega a un error con sesión puede cerrarla desde ahí,
    // por ejemplo un participante que abrió /instructor/courses con la cuenta equivocada.
    @Test
    void errorPageHeaderShowsUserAndLogoutWhenLoggedIn() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.of(
                new CurrentUser("subject-1", "ana@example.com", "Ana Prueba", Role.PARTICIPANT)));

        mvc.perform(errorWithStatus(403))
                .andExpect(content().string(containsString("Ana Prueba")))
                .andExpect(content().string(containsString("action=\"/logout\"")))
                .andExpect(content().string(not(containsString("href=\"/instructor/courses\""))));
    }

    @Test
    void forbiddenUsesOwnPage() throws Exception {
        mvc.perform(errorWithStatus(403))
                .andExpect(content().string(containsString("No tienes permiso")))
                .andExpect(content().string(containsString(INSTITUTION)))
                .andExpect(content().string(not(containsString(WHITELABEL))));
    }

    @Test
    void notFoundUsesOwnPage() throws Exception {
        mvc.perform(errorWithStatus(404))
                .andExpect(content().string(containsString("No encontramos lo que buscas")))
                .andExpect(content().string(not(containsString(WHITELABEL))));
    }

    @Test
    void serverErrorUsesGenericPageWithoutTechnicalDetails() throws Exception {
        mvc.perform(errorWithStatus(500)
                        .requestAttr(RequestDispatcher.ERROR_EXCEPTION, new IllegalStateException("SELECT secreto")))
                .andExpect(content().string(containsString("Ocurrió un problema en el servidor")))
                .andExpect(content().string(not(containsString("SELECT secreto"))))
                .andExpect(content().string(not(containsString(WHITELABEL))));
    }

    /**
     * Spring Boot solo crea el resolvedor de templates/error/&lt;código&gt;.html cuando hay un
     * DispatcherServlet real, que en @WebMvcTest no existe. Se registra el mismo de la aplicación.
     */
    @TestConfiguration
    static class ErrorViews {

        @Bean
        DefaultErrorViewResolver conventionErrorViewResolver(ApplicationContext context) {
            return new DefaultErrorViewResolver(context, new WebProperties.Resources());
        }
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder errorWithStatus(
            int status) {
        // Accept: text/html como un navegador; sin él, Spring responde el error en JSON (para APIs).
        return get("/error").accept(MediaType.TEXT_HTML)
                .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, status).with(oidcLogin());
    }
}
