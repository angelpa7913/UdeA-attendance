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

@Component
public class HmacTokenSigner implements TokenSigner {

    private static final String ALGORITHM = "HmacSHA256";
    private static final String KEY_CONTEXT = "attendance-qr-session-key:";

    private final SecretKeySpec masterKey;

    public HmacTokenSigner(TokenKeyProperties properties) {
        this.masterKey = new SecretKeySpec(properties.tokenKey().getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    @Override
    public String sign(String data, String secret) {
        final byte[] sessionKey = hmac(masterKey, (KEY_CONTEXT + secret).getBytes(StandardCharsets.UTF_8));
        final byte[] signature = hmac(new SecretKeySpec(sessionKey, ALGORITHM), data.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
    }

    @Override
    public boolean verify(String data, String signature, String secret) {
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
