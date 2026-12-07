package com.attendance.enrollment.application.port.out;

public record EnrollmentRow(String participantEmail, String participantName, String externalId,
        String courseCode, String courseGroup, String courseName) {
}
