package com.attendance.reporting.infrastructure.web;

import java.time.ZoneId;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.attendance.identity.api.CurrentUser;
import com.attendance.identity.api.GetCurrentUserUseCase;
import com.attendance.reporting.api.DescribeReportUseCase;
import com.attendance.reporting.api.GenerateReportUseCase;
import com.attendance.reporting.api.GeneratedReport;
import com.attendance.reporting.api.ReportFormat;
import com.attendance.reporting.api.ReportSession;
import com.attendance.shared.config.AttendanceProperties;

/**
 * <h2>Propósito</h2>
 * Controlador delgado: página del reporte y descarga.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: valida, llama el caso de uso y responde.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code GET /instructor/sessions/{id}/report} → vista {@code instructor/report} con curso y fecha;
 *       404 si la sesión no existe o es de otro instructor.</li>
 *   <li>{@code GET /instructor/sessions/{id}/report/download?format=CSV} → archivo.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code identity.api.GetCurrentUserUseCase}</li>
 *   <li>api de reporting</li>
 * </ul>
 */
@Controller
public class ReportController {

    private static final String REPORT_PATH = "/instructor/sessions/{id}/report";
    private static final String REPORT_VIEW = "instructor/report";

    private final GetCurrentUserUseCase getCurrentUser;
    private final DescribeReportUseCase describeReport;
    private final GenerateReportUseCase generateReport;
    private final ZoneId timeZone;

    public ReportController(GetCurrentUserUseCase getCurrentUser, DescribeReportUseCase describeReport,
            GenerateReportUseCase generateReport, AttendanceProperties properties) {
        this.getCurrentUser = getCurrentUser;
        this.describeReport = describeReport;
        this.generateReport = generateReport;
        this.timeZone = properties.timeZone();
    }

    @GetMapping(REPORT_PATH)
    public String report(@PathVariable long id, Model model) {
        final ReportSession session = describeReport.describe(id, currentEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("reportSession", session);
        model.addAttribute("openedAt", session.openedAt().atZone(timeZone));
        model.addAttribute("formats", ReportFormat.values());
        return REPORT_VIEW;
    }

    @GetMapping(REPORT_PATH + "/download")
    public ResponseEntity<byte[]> download(@PathVariable long id, @RequestParam ReportFormat format) {
        final GeneratedReport report = generateReport.generate(id, format, currentEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(report.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(report.fileName()).build().toString())
                .body(report.content());
    }

    // SECURITY: el correo del instructor sale del usuario autenticado, nunca de la URL.
    private String currentEmail() {
        return getCurrentUser.currentUser().map(CurrentUser::email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
