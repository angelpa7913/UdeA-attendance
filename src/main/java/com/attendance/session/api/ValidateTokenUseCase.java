package com.attendance.session.api;

import java.time.Instant;
import java.util.Optional;

/**
 * <h2>Propósito</h2>
 * Puerto de entrada: ¿este token escaneado es auténtico y vigente?
 *
 * <h2>Responsabilidad SOLID</h2>
 * S/I: una pregunta. Lo usa attendance.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>Entrada: {@code String rawToken}.</li>
 *   <li>Salida: {@code Optional<ValidatedSession>}. Vacío = token mal formado, firma inválida o ventana vencida.</li>
 * </ul>
 *
 * <h2>Pasos a implementar</h2>
 * <ol>
 *   <li>Declarar {@code Optional<ValidatedSession> validate(String rawToken);}.</li>
 *   <li>Documentar que una sesión cerrada se devuelve con {@code open = false} (así attendance distingue {@code SessionClosed} de {@code InvalidToken}).</li>
 * </ol>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code ValidatedSession}</li>
 * </ul>
 */
public interface ValidateTokenUseCase {

    /**
     * Valida un token escaneado. Una sesión cerrada se devuelve con {@code open = false}, para que
     * attendance distinga {@code SessionClosed} de {@code InvalidToken}.
     *
     * @param rawToken token tal como llegó
     * @return vacío si el token está mal formado, su firma es inválida o su ventana venció
     */
    Optional<ValidatedSession> validate(String rawToken);

    /**
     * Igual que {@link #validate(String)}, pero juzga la ventana del token contra {@code scannedAt}
     * en lugar de la hora actual. El estado {@code open} sí es el actual.
     *
     * <p>// SECURITY: {@code scannedAt} debe venir del servidor (por ejemplo, guardado en la sesión
     * HTTP al escanear), nunca del cliente. Quien llama decide cuánto atraso acepta.
     *
     * @param rawToken  token tal como llegó
     * @param scannedAt instante en que el servidor recibió el token
     * @return vacío si el token está mal formado, su firma es inválida o su ventana no era vigente en {@code scannedAt}
     */
    Optional<ValidatedSession> validateAt(String rawToken, Instant scannedAt);
}
