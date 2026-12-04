package com.attendance.enrollment.infrastructure.web;

import java.io.IOException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.attendance.enrollment.api.ImportEnrollmentsUseCase;
import com.attendance.enrollment.api.ImportSummary;
import com.attendance.enrollment.api.ListInstructorCoursesUseCase;
import com.attendance.enrollment.infrastructure.config.ImportProperties;
import com.attendance.identity.api.CurrentUser;

/**
 * <h2>Propósito</h2>
 * Controlador delgado: lista los cursos del instructor e importa inscritos.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: valida entrada, llama un caso de uso y responde. Nada de repositorios.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code GET /instructor/courses} → vista {@code instructor/courses}.</li>
 *   <li>{@code POST /instructor/courses/import} (multipart {@code file}) → redirige con el resumen.</li>
 *   <li>Ambas exigen rol de instructor (403 si no). Si otra importación simultánea modificó los mismos
 *       datos, la importación se revierte y el resumen pide intentarlo de nuevo.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code identity.api.CurrentUser} (lo inyecta {@code CurrentUserArgumentResolver})</li>
 *   <li>api de enrollment</li>
 * </ul>
 */
@Controller
public class CourseController {

    private static final Logger LOG = LoggerFactory.getLogger(CourseController.class);
    private static final String COURSES_PATH = "/instructor/courses";
    private static final String COURSES_VIEW = "instructor/courses";
    private static final String REDIRECT_TO_COURSES = "redirect:" + COURSES_PATH;
    private static final String CSV_SOURCE = "csv";
    private static final String CONCURRENT_IMPORT =
            "Otra importación modificó estos mismos datos al mismo tiempo. No se guardó nada: intenta de nuevo.";

    private final ListInstructorCoursesUseCase listInstructorCourses;
    private final ImportEnrollmentsUseCase importEnrollments;
    private final DataSize maxFileSize;

    public CourseController(ListInstructorCoursesUseCase listInstructorCourses,
            ImportEnrollmentsUseCase importEnrollments, ImportProperties importProperties) {
        this.listInstructorCourses = listInstructorCourses;
        this.importEnrollments = importEnrollments;
        this.maxFileSize = importProperties.maxFileSize();
    }

    @GetMapping(COURSES_PATH)
    public String courses(CurrentUser user, Model model) {
        model.addAttribute("courses", listInstructorCourses.coursesOf(user.email()));
        return COURSES_VIEW;
    }

    @PostMapping(COURSES_PATH + "/import")
    public String importFile(@RequestParam("file") MultipartFile file, CurrentUser user,
            RedirectAttributes attributes) throws IOException {
        // SECURITY: el correo del instructor sale del usuario autenticado, nunca de un parámetro.
        attributes.addFlashAttribute("importSummary", importFrom(file, user.email()));
        return REDIRECT_TO_COURSES;
    }

    private ImportSummary importFrom(MultipartFile file, String instructorEmail) throws IOException {
        if (file.getSize() > maxFileSize.toBytes()) {
            LOG.info("Importación rechazada: el archivo pesa {} bytes", file.getSize());
            return new ImportSummary(0, 0, List.of("El archivo pesa más de " + readable(maxFileSize)
                    + ". Divídelo en varios archivos más pequeños e impórtalos por separado."));
        }
        try {
            return importEnrollments.importEnrollments(CSV_SOURCE, file.getInputStream(), instructorEmail);
        } catch (DataIntegrityViolationException e) {
            LOG.warn("Importación revertida: chocó con otra importación simultánea", e);
            return new ImportSummary(0, 0, List.of(CONCURRENT_IMPORT));
        }
    }

    private static String readable(DataSize size) {
        return size.toMegabytes() >= 1 ? size.toMegabytes() + " MB" : size.toKilobytes() + " KB";
    }
}
