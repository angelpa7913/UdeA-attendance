package com.attendance.enrollment.api;

import java.io.InputStream;

public interface ImportEnrollmentsUseCase {

    ImportSummary importEnrollments(String sourceType, InputStream data, String instructorEmail);
}
