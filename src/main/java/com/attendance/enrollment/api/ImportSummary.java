package com.attendance.enrollment.api;

import java.util.List;

public record ImportSummary(int imported, int skipped, List<String> errors) {

    public ImportSummary {
        errors = List.copyOf(errors);
    }
}
