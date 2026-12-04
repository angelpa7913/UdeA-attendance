package com.attendance.session.infrastructure.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.attendance.session.infrastructure.config.TokenKeyProperties;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code HmacTokenSigner} con secretos reales de {@code SecureRandomSecretGenerator}.
 */
class HmacTokenSignerTest {

    private final HmacTokenSigner signer = new HmacTokenSigner(new TokenKeyProperties("clave-maestra-de-pruebas-0123456789abcdef"));
    private final SecureRandomSecretGenerator secrets = new SecureRandomSecretGenerator();

    @Test
    void verifiesItsOwnSignature() {
        final String secret = secrets.newSecret();
        assertThat(signer.verify("12.345", signer.sign("12.345", secret), secret)).isTrue();
    }

    @Test
    void signatureIsUrlSafeAndDeterministic() {
        final String secret = secrets.newSecret();
        assertThat(signer.sign("12.345", secret)).isEqualTo(signer.sign("12.345", secret)).matches("[A-Za-z0-9_-]+");
    }

    @Test
    void rejectsTamperedDataOrSignature() {
        final String secret = secrets.newSecret();
        final String signature = signer.sign("12.345", secret);
        assertThat(signer.verify("12.346", signature, secret)).isFalse();
        assertThat(signer.verify("12.345", signature.substring(1), secret)).isFalse();
    }

    @Test
    void signatureIsUselessWithoutTheMasterKey() {
        // Quien tenga una copia de la base (el secreto de la sesión) pero no la clave maestra no puede firmar.
        final String secret = secrets.newSecret();
        final HmacTokenSigner withAnotherKey =
                new HmacTokenSigner(new TokenKeyProperties("otra-clave-maestra-distinta-0123456789"));
        assertThat(signer.verify("12.345", withAnotherKey.sign("12.345", secret), secret)).isFalse();
    }

    @Test
    void rejectsSignatureMadeWithAnotherSessionSecret() {
        final String signature = signer.sign("12.345", secrets.newSecret());
        assertThat(signer.verify("12.345", signature, secrets.newSecret())).isFalse();
    }
}
