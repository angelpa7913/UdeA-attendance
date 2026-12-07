package com.attendance.reporting.api;

public record GeneratedReport(String fileName, String contentType, byte[] content) {

    public GeneratedReport {
        content = content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }
}
