package com.attendance.identity.domain;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import com.attendance.shared.domain.EmailAddress;

public final class InstructorAllowlist {

    private final Set<String> emails;

    public InstructorAllowlist(Collection<String> emails) {
        this.emails = emails.stream()
                .map(EmailAddress::normalize)
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean contains(String email) {
        return email != null && emails.contains(EmailAddress.normalize(email));
    }
}
