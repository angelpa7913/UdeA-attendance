package com.attendance.session.infrastructure.qr;

/**
 * <h2>Propósito</h2>
 * Dibuja un texto (la URL con el token) como imagen PNG de un código QR.
 *
 * <h2>Responsabilidad SOLID</h2>
 * D: {@code SessionController} depende de esta interfaz y no de la librería; cambiar ZXing por otra
 * solo exige otra implementación. El tamaño lo decide la implementación (configuración), no quien llama.
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code String content}.</li>
 *   <li>Salida: {@code byte[]} PNG.</li>
 * </ul>
 */
public interface QrImageRenderer {

    byte[] render(String content);
}
