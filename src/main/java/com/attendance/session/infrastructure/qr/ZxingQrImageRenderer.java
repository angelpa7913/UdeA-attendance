package com.attendance.session.infrastructure.qr;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.springframework.stereotype.Component;

import com.attendance.session.infrastructure.config.QrProperties;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

@Component
public class ZxingQrImageRenderer implements QrImageRenderer {


    private static final String IMAGE_FORMAT = "PNG";

    private final int size;

    public ZxingQrImageRenderer(QrProperties properties) {
        this.size = properties.imageSize();
    }

    @Override
    public byte[] render(String content) {
        try {
            final BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size);
            final ByteArrayOutputStream output = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, IMAGE_FORMAT, output);
            return output.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("No se pudo generar la imagen del QR", e);
        }
    }
}
