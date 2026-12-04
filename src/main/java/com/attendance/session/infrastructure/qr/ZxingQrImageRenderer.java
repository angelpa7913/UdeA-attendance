package com.attendance.session.infrastructure.qr;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.springframework.stereotype.Component;

import com.attendance.shared.config.AttendanceProperties;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

/**
 * <h2>Propósito</h2>
 * Implementa {@code QrImageRenderer} con ZXing: convierte la URL con el token
 * (ej. {@code https://host/attend?t=...}) en una imagen PNG.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S: solo dibuja el QR. {@code SessionController} lo recibe a través de {@code QrImageRenderer}.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code String content}; el tamaño sale de {@code attendance.qr.image-size}.</li>
 *   <li>Salida: {@code byte[]} PNG.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>ZXing ({@code com.google.zxing})</li>
 *   <li>{@code AttendanceProperties} (shared)</li>
 * </ul>
 */
@Component
public class ZxingQrImageRenderer implements QrImageRenderer {


    private static final String IMAGE_FORMAT = "PNG";

    private final int size;

    public ZxingQrImageRenderer(AttendanceProperties properties) {
        this.size = properties.qr().imageSize();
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
