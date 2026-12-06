package com.attendance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.attendance.enrollment.api.CourseSummary;
import com.attendance.enrollment.api.ListInstructorCoursesUseCase;
import com.attendance.session.api.CurrentToken;
import com.attendance.session.api.GetCurrentTokenUseCase;
import com.attendance.session.application.port.out.SessionRepository;
import com.attendance.session.domain.ClassSession;

/**
 * <h2>Propósito</h2>
 * Prueba de punta a punta con la aplicación completa: seguridad real, todos los módulos, base de
 * datos H2 y las mismas migraciones Flyway de producción. Solo el login con el proveedor se simula
 * ({@code oidcLogin()}), porque depende de un servicio externo. El reloj es controlable
 * ({@code MutableClock}): la prueba no depende de cuánto tarde ni de la hora real.
 *
 * <h2>Recorrido</h2>
 * Instructor inicial importa un CSV → abre una sesión → participantes escanean (con sesión y sin
 * ella) → duplicado y no inscrito → contador → cierra → descarga el reporte → escaneo tardío.
 *
 * <h2>Por qué no hay internet</h2>
 * Con {@code issuer-uri} Spring descarga la configuración del proveedor al arrancar. Aquí el registro
 * {@code oidc} apunta a un proveedor "offline" con URLs escritas a mano que nunca se llaman.
 */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:e2e;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "OIDC_CLIENT_ID=test-client",
    "OIDC_CLIENT_SECRET=test-secret",
    "OIDC_ISSUER_URI=https://unused.example.com",
    "spring.security.oauth2.client.registration.oidc.provider=offline",
    "spring.security.oauth2.client.provider.offline.authorization-uri=https://idp.example.com/authorize",
    "spring.security.oauth2.client.provider.offline.token-uri=https://idp.example.com/token",
    "spring.security.oauth2.client.provider.offline.jwk-set-uri=https://idp.example.com/jwks",
    "spring.security.oauth2.client.provider.offline.user-name-attribute=sub",
    "attendance.institution-name=Institución de prueba",
    "attendance.allowed-email-domains=example.com",
    "attendance.instructor-emails=profe@example.com",
    "attendance.session.token-key=clave-maestra-de-pruebas-0123456789abcdef"
})
@AutoConfigureMockMvc
@Import(AttendanceFlowIntegrationTest.ControlledClock.class)
class AttendanceFlowIntegrationTest {

    private static final String INSTRUCTOR = "profe@example.com";
    private static final String ANA = "ana@example.com";
    private static final String BRUNO = "bruno@example.com";
    private static final String OUTSIDER = "intruso@example.com";
    // Martes a media mañana en Bogotá; el reloj solo avanza cuando la prueba lo pide.
    private static final Instant START = Instant.parse("2026-03-03T15:00:00Z");
    private static final String CSV = """
            email,full_name,course_code,course_group,course_name,external_id
            ana@example.com,Ana Prueba,MAT-101,01,Cálculo,A-1
            bruno@example.com,Bruno Prueba,MAT-101,01,Cálculo,B-2
            carla@example.com,Carla Prueba,MAT-101,01,Cálculo,C-3
            """;
    // Separador ; (Excel en español) y un nombre entre comillas con una coma dentro.
    private static final String EMPTY_COURSE_CSV = """
            email;full_name;course_code;course_group;course_name
            ana@example.com;"Prueba, Ana";FIS-201;02;Física
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ListInstructorCoursesUseCase listInstructorCourses;

    @Autowired
    private GetCurrentTokenUseCase getCurrentToken;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private MutableClock clock;

    @BeforeEach
    void resetClock() {
        clock.set(START);
    }

    @Test
    void fullAttendanceFlow() throws Exception {
        final long courseId = importCourse(CSV, "MAT-101");
        final long sessionId = startSession(courseId);

        // Participante con sesión iniciada: escanea y confirma; el segundo escaneo es duplicado.
        attend(ANA, sessionId).andExpect(content().string(containsString("Asistencia registrada")));
        attend(ANA, sessionId).andExpect(content().string(containsString("Ya habías registrado")));
        // Alguien que no está en el curso.
        attend(OUTSIDER, sessionId).andExpect(content().string(containsString("No estás inscrito")));
        // Participante sin sesión: valida el QR, va al login y al volver registra.
        scanBeforeLogin(BRUNO, sessionId);

        mvc.perform(get("/instructor/sessions/{id}/count", sessionId).with(instructor(INSTRUCTOR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2));

        final String token = currentToken(sessionId);
        closeSession(sessionId);
        mvc.perform(get("/instructor/sessions/{id}/report", sessionId).with(instructor(INSTRUCTOR)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("MAT-101 · 01")));
        final String report = downloadReport(sessionId);
        assertThat(report).contains("MAT-101").doesNotContain(OUTSIDER);
        // Una fila por inscrito: Ana y Bruno asistieron; Carla, inscrita, faltó.
        assertThat(report.lines().filter(line -> line.contains(ANA) || line.contains(BRUNO)))
                .hasSize(2).allMatch(line -> line.contains(",sí,"));
        assertThat(report.lines().filter(line -> line.contains("carla@example.com")))
                .singleElement().asString().endsWith(",no,");

        // Escaneo tardío con un QR que era válido: la sesión ya está cerrada.
        mvc.perform(get("/attend").param("t", token).with(user(ANA)))
                .andExpect(content().string(containsString("La sesión ya fue cerrada")));
    }

    @Test
    void sessionWithoutAttendeesListsAbsenteesOnlyForItsInstructor() throws Exception {
        final long sessionId = startSession(importCourse(EMPTY_COURSE_CSV, "FIS-201"));
        closeSession(sessionId);
        // Nadie asistió, pero el reporte lista a la inscrita como ausente.
        assertThat(downloadReport(sessionId).lines()).hasSize(2).last().asString()
                .contains(ANA, "FIS-201").endsWith(",no,");
        // Otro instructor no ve reportes ajenos (propiedad del recurso → 404).
        mvc.perform(get("/instructor/sessions/{id}/report", sessionId).with(instructor(OUTSIDER)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/instructor/sessions/{id}/report/download", sessionId)
                        .param("format", "CSV").with(instructor(OUTSIDER)))
                .andExpect(status().isNotFound());
    }

    @Test
    void databaseAllowsOnlyOneOpenSessionPerCourse() throws Exception {
        // Simula el doble clic que gana la carrera: dos inserciones de sesión abierta del mismo curso.
        final long courseId = importCourse(CSV.replace("MAT-101", "QUI-301"), "QUI-301");
        final Instant now = clock.instant();
        assertThat(sessionRepository.saveNewOpen(ClassSession.open(courseId, INSTRUCTOR, "secreto-1", now)))
                .isPresent();
        assertThat(sessionRepository.saveNewOpen(ClassSession.open(courseId, INSTRUCTOR, "secreto-2", now)))
                .isEmpty();
        // Al cerrarla se libera el curso.
        final ClassSession open = sessionRepository.findOpenByCourse(courseId).orElseThrow();
        sessionRepository.save(open.close(now));
        assertThat(sessionRepository.saveNewOpen(ClassSession.open(courseId, INSTRUCTOR, "secreto-3", now)))
                .isPresent();
    }

    @Test
    void forgottenSessionExpiresAndANewOneCanBeStarted() throws Exception {
        final long courseId = importCourse(CSV.replace("MAT-101", "BIO-110"), "BIO-110");
        final long sessionId = startSession(courseId);

        // El instructor olvidó cerrarla: pasada la duración máxima (240 min) ya no proyecta QR.
        clock.advance(Duration.ofMinutes(241));
        mvc.perform(get("/instructor/sessions/{id}", sessionId).with(instructor(INSTRUCTOR)))
                .andExpect(status().isNotFound());

        // Abrir de nuevo la cierra (en el instante del vencimiento) y crea otra.
        assertThat(startSession(courseId)).isNotEqualTo(sessionId);
        assertThat(sessionRepository.findById(sessionId).orElseThrow().closedAt())
                .contains(START.plus(Duration.ofMinutes(240)));
    }

    @Test
    void participantCannotUseInstructorPages() throws Exception {
        // SecurityConfig lo frena antes de llegar a cualquier controlador de /instructor/**.
        mvc.perform(get("/instructor/courses").with(user(ANA)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/instructor/sessions/{id}/count", 1).with(user(ANA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousUserIsSentToLoginForProtectedPages() throws Exception {
        mvc.perform(get("/instructor/courses"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/oauth2/authorization/oidc"));
    }

    // --- Pasos ---

    private long importCourse(String csv, String courseCode) throws Exception {
        final MockMultipartFile file =
                new MockMultipartFile("file", "inscritos.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/instructor/courses/import").file(file).with(instructor(INSTRUCTOR)).with(csrf()))
                .andExpect(redirectedUrl("/instructor/courses"));

        mvc.perform(get("/instructor/courses").with(instructor(INSTRUCTOR)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(courseCode)));
        return listInstructorCourses.coursesOf(INSTRUCTOR).stream()
                .filter(course -> courseCode.equals(course.code()))
                .map(CourseSummary::id)
                .findFirst()
                .orElseThrow();
    }

    private long startSession(long courseId) throws Exception {
        final MvcResult result = mvc.perform(post("/instructor/sessions")
                        .param("courseId", String.valueOf(courseId)).with(instructor(INSTRUCTOR)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        final String location = Objects.requireNonNull(result.getResponse().getRedirectedUrl(), "sin redirección");
        assertThat(location).startsWith("/instructor/sessions/");
        final long sessionId = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));

        mvc.perform(get("/instructor/sessions/{id}", sessionId).with(instructor(INSTRUCTOR)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"qr\"")));
        mvc.perform(get("/instructor/sessions/{id}/qr.png", sessionId).with(instructor(INSTRUCTOR)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"));
        return sessionId;
    }

    // Escanear (GET, no registra) → ver el botón → tocarlo (POST con CSRF, registra).
    private ResultActions attend(String email, long sessionId) throws Exception {
        final MockHttpSession httpSession = new MockHttpSession();
        mvc.perform(get("/attend").param("t", currentToken(sessionId)).session(httpSession).with(user(email)))
                .andExpect(redirectedUrl("/attend/confirm"));
        return confirm(email, httpSession);
    }

    private void scanBeforeLogin(String email, long sessionId) throws Exception {
        final MockHttpSession httpSession = new MockHttpSession();
        mvc.perform(get("/attend").param("t", currentToken(sessionId)).session(httpSession))
                .andExpect(redirectedUrl("/attend/confirm"));
        confirm(email, httpSession).andExpect(content().string(containsString("Asistencia registrada")));
    }

    private ResultActions confirm(String email, MockHttpSession httpSession) throws Exception {
        mvc.perform(get("/attend/confirm").session(httpSession).with(user(email)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Registrar mi asistencia")));
        return mvc.perform(post("/attend/confirm").session(httpSession).with(user(email)).with(csrf()))
                .andExpect(status().isOk());
    }

    private void closeSession(long sessionId) throws Exception {
        mvc.perform(post("/instructor/sessions/{id}/close", sessionId).with(instructor(INSTRUCTOR)).with(csrf()))
                .andExpect(redirectedUrl("/instructor/sessions/" + sessionId + "/report"));
    }

    private String downloadReport(long sessionId) throws Exception {
        return mvc.perform(get("/instructor/sessions/{id}/report/download", sessionId)
                        .param("format", "CSV").with(instructor(INSTRUCTOR)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    // --- Utilidades ---

    private String currentToken(long sessionId) {
        return getCurrentToken.currentToken(sessionId, INSTRUCTOR).map(CurrentToken::value).orElseThrow();
    }

    private static OidcLoginRequestPostProcessor user(String email) {
        return oidcLogin().idToken(token -> token.subject(email).claim("email", email));
    }

    /** Reemplaza el reloj del sistema (ClockConfig) por uno que la prueba controla. */
    @TestConfiguration
    static class ControlledClock {

        @Bean
        @Primary
        MutableClock controlledClock() {
            return new MutableClock(START);
        }
    }

    // La authority que DomainRestrictedOidcUserService asigna al iniciar sesión a un instructor.
    private static OidcLoginRequestPostProcessor instructor(String email) {
        return user(email).authorities(new SimpleGrantedAuthority("ROLE_INSTRUCTOR"));
    }
}
