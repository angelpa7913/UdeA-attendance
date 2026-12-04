package com.attendance.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * <h2>Propósito</h2>
 * Escenarios de {@code EmailAddress} y {@code EmailDomainPolicy}: la regla que comparten el login y la
 * importación.
 */
class EmailAddressTest {

    @Test
    void normalizesCaseAndSpaces() {
        assertThat(EmailAddress.parse("  Ana@UdeA.edu.CO ")).map(EmailAddress::value).contains("ana@udea.edu.co");
    }

    @Test
    void extractsDomain() {
        assertThat(new EmailAddress("ana@x.com").domain()).isEqualTo("x.com");
    }

    @Test
    void rejectsMalformedAddresses() {
        assertThat(List.of("", "ana", "@x.com", "ana@", "ana@b@x.com"))
                .allSatisfy(raw -> assertThat(EmailAddress.parse(raw)).isEmpty());
        assertThat(EmailAddress.parse(null)).isEmpty();
        assertThatThrownBy(() -> new EmailAddress("ana")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void normalizeDoesNotValidate() {
        assertThat(EmailAddress.normalize(" Sin-Arroba ")).isEqualTo("sin-arroba");
        assertThat(EmailAddress.normalize(null)).isEmpty();
    }

    @Test
    void policyAllowsOnlyConfiguredDomainsIgnoringCase() {
        final EmailDomainPolicy policy = new EmailDomainPolicy(List.of("UdeA.edu.co"));
        assertThat(policy.isAllowed(new EmailAddress("ana@udea.edu.co"))).isTrue();
        assertThat(policy.isAllowed(new EmailAddress("ana@gmail.com"))).isFalse();
        // Los subdominios no se aceptan implícitamente.
        assertThat(policy.isAllowed(new EmailAddress("ana@sub.udea.edu.co"))).isFalse();
    }

    @Test
    void policyRequiresAtLeastOneDomain() {
        assertThatThrownBy(() -> new EmailDomainPolicy(List.of())).isInstanceOf(IllegalArgumentException.class);
    }
}
