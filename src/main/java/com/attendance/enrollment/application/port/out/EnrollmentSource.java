package com.attendance.enrollment.application.port.out;

import java.io.InputStream;
import java.util.List;

public interface EnrollmentSource {

    boolean supports(String sourceType);

    List<EnrollmentRow> read(InputStream data);
}
