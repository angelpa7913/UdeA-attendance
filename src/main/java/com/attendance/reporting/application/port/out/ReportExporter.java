package com.attendance.reporting.application.port.out;

import java.util.List;

import com.attendance.reporting.api.ReportFormat;

public interface ReportExporter {

    boolean supports(ReportFormat format);

    byte[] export(List<ReportRow> rows);
}
