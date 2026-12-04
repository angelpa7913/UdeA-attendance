package com.attendance.enrollment.infrastructure.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.attendance.enrollment.api.ImportEnrollmentsUseCase;
import com.attendance.enrollment.api.ImportSummary;
import com.attendance.enrollment.api.ListInstructorCoursesUseCase;
import com.attendance.enrollment.infrastructure.config.ImportProperties;
import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.identity.api.Role;
import com.attendance.identity.infrastructure.security.DomainRestrictedOidcUserService;
import com.attendance.identity.infrastructure.security.LoginFailureHandler;
import com.attendance.identity.infrastructure.security.SecurityConfig;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios web de {@code CourseController}: solo un instructor ve sus cursos e importa, y un choque
 * con otra importación se explica en el resumen en vez de terminar en un error 500.
 */
@WebMvcTest(controllers = CourseController.class, properties = {
    "attendance.institution-name=Institución de prueba",
    "attendance.allowed-email-domains=example.com",
    "attendance.qr.window-seconds=20",
    "attendance.qr.tolerance-windows=1",
    "attendance.qr.login-grace-seconds=120",
    "attendance.qr.image-size=480",
    "attendance.session.max-duration-minutes=240"
})
@EnableConfigurationProperties({AttendanceProperties.class, ImportProperties.class})
@Import({SecurityConfig.class, LoginFailureHandler.class})
class CourseControllerTest {

    private static final MockMultipartFile FILE =
            new MockMultipartFile("file", "inscritos.csv", "text/csv", "email\n".getBytes());

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GetCurrentUserUseCase getCurrentUser;

    @MockitoBean
    private ListInstructorCoursesUseCase listInstructorCourses;

    @MockitoBean
    private ImportEnrollmentsUseCase importEnrollments;

    @MockitoBean
    private DomainRestrictedOidcUserService oidcUserService;

    @MockitoBean
    private ClientRegistrationRepository clientRegistrations;

    @Test
    void participantCannotSeeCourses() throws Exception {
        mvc.perform(get("/instructor/courses").with(oidcLogin())).andExpect(status().isForbidden());
        verifyNoInteractions(listInstructorCourses);
    }

    @Test
    void participantCannotImport() throws Exception {
        mvc.perform(multipart("/instructor/courses/import").file(FILE).with(oidcLogin()).with(csrf()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(importEnrollments);
    }

    @Test
    void missingCurrentUserIsUnauthorized() throws Exception {
        // CurrentUserArgumentResolver: sin usuario en una ruta protegida solo puede ser un error.
        given(getCurrentUser.currentUser()).willReturn(Optional.empty());
        mvc.perform(get("/instructor/courses").with(instructor())).andExpect(status().isUnauthorized());
        verifyNoInteractions(listInstructorCourses);
    }

    @Test
    void instructorSeesCourses() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.of(user(Role.INSTRUCTOR)));
        given(listInstructorCourses.coursesOf("profe@example.com")).willReturn(List.of());
        mvc.perform(get("/instructor/courses").with(instructor())).andExpect(status().isOk());
    }

    @Test
    void fileOverLimitIsExplainedWithoutImporting() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.of(user(Role.INSTRUCTOR)));
        final MockMultipartFile big = new MockMultipartFile("file", "inscritos.csv", "text/csv",
                new byte[1024 * 1024 + 1]);
        mvc.perform(multipart("/instructor/courses/import").file(big).with(instructor()).with(csrf()))
                .andExpect(redirectedUrl("/instructor/courses"))
                .andExpect(flash().attribute("importSummary", new ImportSummary(0, 0, List.of(
                        "El archivo pesa más de 1 MB. Divídelo en varios archivos más pequeños e impórtalos "
                                + "por separado."))));
        verifyNoInteractions(importEnrollments);
    }

    @Test
    void concurrentImportIsExplainedInSummary() throws Exception {
        given(getCurrentUser.currentUser()).willReturn(Optional.of(user(Role.INSTRUCTOR)));
        given(importEnrollments.importEnrollments(eq("csv"), any(), eq("profe@example.com")))
                .willThrow(new DataIntegrityViolationException("uk_participants_email"));
        mvc.perform(multipart("/instructor/courses/import").file(FILE).with(instructor()).with(csrf()))
                .andExpect(redirectedUrl("/instructor/courses"))
                .andExpect(flash().attribute("importSummary", new ImportSummary(0, 0, List.of(
                        "Otra importación modificó estos mismos datos al mismo tiempo. No se guardó nada: "
                                + "intenta de nuevo."))));
    }

    // SecurityConfig exige la authority que DomainRestrictedOidcUserService asigna al iniciar sesión.
    private static OidcLoginRequestPostProcessor instructor() {
        return oidcLogin().authorities(new SimpleGrantedAuthority("ROLE_INSTRUCTOR"));
    }

    private static CurrentUser user(Role role) {
        return new CurrentUser("subject-1", "profe@example.com", "Profe", role);
    }
}
