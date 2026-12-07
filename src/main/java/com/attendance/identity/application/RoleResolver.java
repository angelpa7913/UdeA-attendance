package com.attendance.identity.application;

import org.springframework.stereotype.Component;

import com.attendance.identity.api.InstructorDirectory;
import com.attendance.identity.api.Role;
import com.attendance.identity.domain.InstructorAllowlist;

@Component
public class RoleResolver {

    private final InstructorDirectory instructorDirectory;
    private final InstructorAllowlist instructorAllowlist;

    public RoleResolver(InstructorDirectory instructorDirectory, InstructorAllowlist instructorAllowlist) {
        this.instructorDirectory = instructorDirectory;
        this.instructorAllowlist = instructorAllowlist;
    }

    public Role roleOf(String email) {
        final boolean instructor = instructorAllowlist.contains(email) || instructorDirectory.isInstructor(email);
        return instructor ? Role.INSTRUCTOR : Role.PARTICIPANT;
    }
}
