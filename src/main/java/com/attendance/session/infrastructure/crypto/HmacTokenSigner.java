package com.attendance.session.infrastructure.crypto;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.attendance.session.application.port.out.TokenSigner;
import com.attendance.session.infrastructure.config.TokenKeyProperties;

/**
 * <h2>Propósito</h2>
 * Implementa {@code TokenSigner} con HMAC-SHA256 y Base64 URL-safe.
 *
 * <h2>Responsabilidad SOLID</h2>
 * S/L: solo criptografía; reemplazable por otro algoritmo sin tocar servicios.<br>
 *
 * <h2>Entradas / salidas</h2>
 * <ul>
 *   <li>{@code sign(data, secret)} → Base64 URL-safe sin relleno de
 *       {@code HMAC(HMAC(tokenKey, contexto + secret), data)}. {@code tokenKey} es la clave maestra
 *       ({@code TokenKeyProperties}); {@code secret}, el aleatorio de la sesión guardado en la base.</li>
 *   <li>{@code verify(data, signature, secret)} → boolean.</li>
 * </ul>
 *
 * <h2>Depende de</h2>
 * <ul>
 *   <li>{@code TokenSigner} (port.out)</li>
 *   <li>{@code javax.crypto}, {@code java.security}</li>
 * </ul>
 */
@Component
public class HmacTokenSigner implements TokenSigner {

    private static final String ALGORITHM = "HmacSHA256";
    // Separa este uso de la clave maestra de cualquier otro que pudiera tener en el futuro.
    private static final String KEY_CONTEXT = "attendance-qr-session-key:";

    private final SecretKeySpec masterKey;

    public HmacTokenSigner(TokenKeyProperties properties) {
        this.masterKey = new SecretKeySpec(properties.tokenKey().getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    // SECURITY: la clave de la sesión se deriva de la clave maestra (variable de entorno) y del secreto
    // guardado en la base; con solo una de las dos no se puede firmar.
    @Override
    public String sign(String data, String secret) {
        final byte[] sessionKey = hmac(masterKey, (KEY_CONTEXT + secret).getBytes(StandardCharsets.UTF_8));
        final byte[] signature = hmac(new SecretKeySpec(sessionKey, ALGORITHM), data.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
    }

    @Override
    public boolean verify(String data, String signature, String secret) {
        // SECURITY: comparación en tiempo constante, nunca equals.
        return MessageDigest.isEqual(sign(data, secret).getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] hmac(SecretKeySpec key, byte[] data) {
        try {
            final Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return mac.doFinal(data);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("No se pudo firmar el token", e);
        }
    }
}
