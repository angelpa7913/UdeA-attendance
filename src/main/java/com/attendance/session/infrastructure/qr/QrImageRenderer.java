package com.attendance.session.infrastructure.qr;

public interface QrImageRenderer {

    byte[] render(String content);
}
