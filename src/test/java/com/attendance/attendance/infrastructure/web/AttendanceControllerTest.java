package com.attendance.attendance.infrastructure.web;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.attendance.attendance.api.CheckInPreparation;
import com.attendance.attendance.api.PrepareCheckInUseCase;
import com.attendance.attendance.api.RegisterAttendanceUseCase;
import com.attendance.attendance.api.RegistrationResult;
import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.identity.api.Role;
import com.attendance.identity.infrastructure.security.DomainRestrictedOidcUserService;
import com.attendance.identity.infrastructure.security.LoginFailureHandler;
import com.attendance.identity.infrastructure.security.SecurityConfig;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Verifica el escaneo sin sesión: {@code /attend} valida el QR antes del login (vence en segundos)
 * y {@code /attend/confirm} completa el registro con el instante del escaneo al volver.
 */
@WebMvcTest(controllers = AttendanceController.class, properties = {
    "attendance.institution-name=Institución de prueba",
    "attendance.allowed-email-domains=example.com",
    "attendance.qr.window-seconds=20",
    "attendance.qr.tolerance-windows=1",
    "attendance.qr.login-grace-seconds=120",
    "attendance.qr.image-size=480",
    "attendance.session.max-duration-minutes=240"
})
@EnableConfigurationProperties(AttendanceProperties.class)
@Import({SecurityConfig.class, LoginFailureHandler.class})
class AttendanceControllerTest {

    private static final String TOKEN = "1.50.firma";
    private static final String EMAIL = "ana@example.com";
    private static final Instant NOW = Instant.ofEpochSecond(1_000);
    private static final String PENDING = PendingCheckIn.class.getName();

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GetCurrentUserUseCase getCurrentUser;

    @MockitoBean
    private RegisterAttendanceUseCase registerAttendance;

    @MockitoBean
    private PrepareCheckInUseCase prepareCheckIn;

    @MockitoBean
    private DomainRestrictedOidcUserService oidcUserService;

    @MockitoBean
    private ClientRegistrationRepository clientRegistrations;

    @Test
    void anonymousScanWithValidTokenKeepsPendingCheckInAndGoesToConfirm() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.empty());
        given(prepareCheckIn.prepare(TOKEN)).willReturn(new CheckInPreparation.Ready(NOW));

        mvc.perform(get("/attend").param("t", TOKEN))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/attend/confirm"))
                .andExpect(request().sessionAttribute(PENDING, new PendingCheckIn(TOKEN, NOW)));
        verifyNoInteractions(registerAttendance);
    }

    @Test
    void anonymousScanWithInvalidTokenShowsErrorWithoutLogin() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.empty());
        given(prepareCheckIn.prepare(TOKEN))
                .willReturn(new CheckInPreparation.Rejected(new RegistrationResult.InvalidToken()));

        mvc.perform(get("/attend").param("t", TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("QR inválido o vencido")));
    }

    @Test
    void confirmRequiresLogin() throws Exception {
        // Con el repositorio de clientes simulado Spring redirige a /login; en la app real, con un
        // solo proveedor, va directo a /oauth2/authorization/oidc. Lo que importa: no registra.
        mvc.perform(get("/attend/confirm"))
                .andExpect(status().is3xxRedirection());
        verifyNoInteractions(registerAttendance);
    }

    @Test
    void confirmationPageShowsButtonWithoutRegistering() throws Exception {
        final MockHttpSession httpSession = pendingSession(NOW);
        given(getCurrentUser.currentUser()).willReturn(Optional.of(participant()));

        mvc.perform(get("/attend/confirm").session(httpSession).with(oidcLogin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Registrar mi asistencia")))
                .andExpect(content().string(containsString(EMAIL)))
                .andExpect(request().sessionAttribute(PENDING, new PendingCheckIn(TOKEN, NOW)));
        verifyNoInteractions(registerAttendance);
    }

    @Test
    void confirmRegistersWithScanInstantAndConsumesPendingCheckIn() throws Exception {
        final Instant scannedAt = NOW.minusSeconds(60);
        final MockHttpSession httpSession = pendingSession(scannedAt);
        given(getCurrentUser.currentUser()).willReturn(Optional.of(participant()));
        given(registerAttendance.register(TOKEN, EMAIL, scannedAt))
                .willReturn(new RegistrationResult.Registered(1L, NOW));

        mvc.perform(post("/attend/confirm").session(httpSession).with(oidcLogin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Asistencia registrada")))
                .andExpect(request().sessionAttributeDoesNotExist(PENDING));
    }

    @Test
    void confirmWithoutCsrfTokenIsRejected() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.of(participant()));

        mvc.perform(post("/attend/confirm").session(pendingSession(NOW)).with(oidcLogin()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(registerAttendance);
    }

    @Test
    void confirmWithoutPendingCheckInGoesHome() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.of(participant()));

        mvc.perform(get("/attend/confirm").with(oidcLogin()))
                .andExpect(redirectedUrl("/"));
        mvc.perform(post("/attend/confirm").with(oidcLogin()).with(csrf()))
                .andExpect(redirectedUrl("/"));
        verifyNoInteractions(registerAttendance);
    }

    @Test
    void loggedInScanAlsoAsksForConfirmation() throws Exception {
        // SECURITY: el GET nunca registra, ni siquiera con sesión iniciada.
        given(getCurrentUser.currentUser()).willReturn(Optional.of(participant()));
        given(prepareCheckIn.prepare(TOKEN)).willReturn(new CheckInPreparation.Ready(NOW));

        mvc.perform(get("/attend").param("t", TOKEN).with(oidcLogin()))
                .andExpect(redirectedUrl("/attend/confirm"));
        verifyNoInteractions(registerAttendance);
    }

    @ParameterizedTest
    @MethodSource("resultsAndTexts")
    void everyResultHasItsMessage(RegistrationResult result, String text) throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.of(participant()));
        given(registerAttendance.register(TOKEN, EMAIL, NOW)).willReturn(result);

        mvc.perform(post("/attend/confirm").session(pendingSession(NOW)).with(oidcLogin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(text)));
    }

    static Stream<Arguments> resultsAndTexts() {
        return Stream.of(
                Arguments.of(new RegistrationResult.Registered(1L, NOW), "Asistencia registrada"),
                Arguments.of(new RegistrationResult.AlreadyRegistered(), "Ya habías registrado"),
                Arguments.of(new RegistrationResult.InvalidToken(), "QR inválido o vencido"),
                Arguments.of(new RegistrationResult.SessionClosed(), "La sesión ya fue cerrada"),
                Arguments.of(new RegistrationResult.NotEnrolled(), "No estás inscrito"));
    }

    private static MockHttpSession pendingSession(Instant scannedAt) {
        final MockHttpSession httpSession = new MockHttpSession();
        httpSession.setAttribute(PENDING, new PendingCheckIn(TOKEN, scannedAt));
        return httpSession;
    }

    private static CurrentUser participant() {
        return new CurrentUser("subject-1", EMAIL, "Ana Prueba", Role.PARTICIPANT);
    }
}
