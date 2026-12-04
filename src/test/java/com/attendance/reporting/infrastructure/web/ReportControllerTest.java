package com.attendance.reporting.infrastructure.web;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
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

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.identity.api.Role;
import com.attendance.identity.infrastructure.security.DomainRestrictedOidcUserService;
import com.attendance.identity.infrastructure.security.LoginFailureHandler;
import com.attendance.identity.infrastructure.security.SecurityConfig;
import com.attendance.reporting.api.DescribeReportUseCase;
import com.attendance.reporting.api.GenerateReportUseCase;
import com.attendance.reporting.api.GeneratedReport;
import com.attendance.reporting.api.ReportFormat;
import com.attendance.reporting.api.ReportSession;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios web de {@code ReportController}: un instructor solo ve y descarga reportes de sus sesiones,
 * y la descarga llega como archivo adjunto.
 */
@WebMvcTest(controllers = ReportController.class, properties = {
    "attendance.institution-name=Institución de prueba",
    "attendance.allowed-email-domains=example.com",
    "attendance.time-zone=America/Bogota"
})
@EnableConfigurationProperties(AttendanceProperties.class)
@Import({SecurityConfig.class, LoginFailureHandler.class})
class ReportControllerTest {

    private static final String EMAIL = "profe@example.com";
    private static final long SESSION_ID = 5L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GetCurrentUserUseCase getCurrentUser;

    @MockitoBean
    private DescribeReportUseCase describeReport;

    @MockitoBean
    private GenerateReportUseCase generateReport;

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
    void reportPageShowsCourseOfOwnSession() throws Exception {
        given(describeReport.describe(SESSION_ID, EMAIL)).willReturn(Optional.of(
                new ReportSession(SESSION_ID, "MAT-101", "01", "Cálculo", Instant.parse("2026-03-03T15:00:00Z"))));

        mvc.perform(get("/instructor/sessions/5/report").with(instructor()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("MAT-101")));
    }

    @Test
    void foreignSessionIsNotFound() throws Exception {
        given(describeReport.describe(SESSION_ID, EMAIL)).willReturn(Optional.empty());
        given(generateReport.generate(SESSION_ID, ReportFormat.CSV, EMAIL)).willReturn(Optional.empty());

        mvc.perform(get("/instructor/sessions/5/report").with(instructor())).andExpect(status().isNotFound());
        mvc.perform(get("/instructor/sessions/5/report/download").param("format", "CSV").with(instructor()))
                .andExpect(status().isNotFound());
    }

    @Test
    void downloadIsAnAttachmentWithTheReportFileName() throws Exception {
        given(generateReport.generate(SESSION_ID, ReportFormat.CSV, EMAIL)).willReturn(Optional.of(
                new GeneratedReport("Institucion-5-2026-03-03.csv", "text/csv; charset=UTF-8",
                        "a,b\n".getBytes(StandardCharsets.UTF_8))));

        mvc.perform(get("/instructor/sessions/5/report/download").param("format", "CSV").with(instructor()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"Institucion-5-2026-03-03.csv\""))
                .andExpect(header().string("Content-Type", containsString("text/csv")))
                .andExpect(content().string("a,b\n"));
    }

    @Test
    void participantCannotSeeReports() throws Exception {
        mvc.perform(get("/instructor/sessions/5/report").with(oidcLogin())).andExpect(status().isForbidden());
        verifyNoInteractions(describeReport, generateReport);
    }

    // SecurityConfig exige la authority que DomainRestrictedOidcUserService asigna al iniciar sesión.
    private static OidcLoginRequestPostProcessor instructor() {
        return oidcLogin().authorities(new SimpleGrantedAuthority("ROLE_INSTRUCTOR"));
    }
}
