package com.attendance.enrollment.application;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.attendance.enrollment.application.port.out.EnrollmentImportRepository;
import com.attendance.enrollment.application.port.out.EnrollmentRow;
import com.attendance.enrollment.domain.Course;
import com.attendance.enrollment.domain.Enrollment;
import com.attendance.enrollment.domain.Participant;
import com.attendance.shared.domain.EmailAddress;

final class ImportBatch {

    private final EnrollmentImportRepository repository;
    private final String instructorEmail;
    private final Map<CourseKey, Course> courses;
    private final Map<String, Participant> participants;

    private ImportBatch(EnrollmentImportRepository repository, String instructorEmail, Map<CourseKey, Course> courses,
            Map<String, Participant> participants) {
        this.repository = repository;
        this.instructorEmail = instructorEmail;
        this.courses = courses;
        this.participants = participants;
    }

    static ImportBatch load(EnrollmentImportRepository repository, List<EnrollmentRow> validRows, String instructorEmail) {
        final List<String> codes = validRows.stream().map(row -> row.courseCode().strip()).distinct().toList();
        final List<String> emails = validRows.stream().map(row -> EmailAddress.normalize(row.participantEmail()))
                .distinct().toList();
        final Map<CourseKey, Course> courses = repository.findCoursesByCodes(codes).stream()
                .collect(Collectors.toMap(CourseKey::of, Function.identity(), (first, second) -> first, HashMap::new));
        final Map<String, Participant> participants = repository.findParticipantsByEmails(emails).stream()
                .collect(Collectors.toMap(Participant::email, Function.identity(), (first, second) -> first,
                        HashMap::new));
        return new ImportBatch(repository, instructorEmail, courses, participants);
    }

    Optional<Enrollment> enrollmentFor(EnrollmentRow row) {
        final Course course = courses.computeIfAbsent(CourseKey.of(row), key -> repository.saveCourse(
                Course.create(row.courseCode(), row.courseGroup(), row.courseName(), instructorEmail)));
        if (!course.isInstructedBy(instructorEmail)) {
            return Optional.empty();
        }
        final Participant participant = participants.computeIfAbsent(EmailAddress.normalize(row.participantEmail()),
                email -> repository.saveParticipant(
                        Participant.create(row.participantEmail(), row.participantName(), row.externalId())));
        return Optional.of(new Enrollment(participant.id().orElseThrow(), course.id().orElseThrow()));
    }

    private record CourseKey(String code, String group) {

        static CourseKey of(Course course) {
            return new CourseKey(course.code(), course.group());
        }

        static CourseKey of(EnrollmentRow row) {
            return new CourseKey(row.courseCode().strip(), row.courseGroup().strip());
        }
    }
}
