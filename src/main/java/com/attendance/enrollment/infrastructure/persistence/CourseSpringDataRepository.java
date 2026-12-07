package com.attendance.enrollment.infrastructure.persistence;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseSpringDataRepository extends JpaRepository<CourseJpaEntity, Long> {

    List<CourseJpaEntity> findByInstructorEmail(String email);

    boolean existsByInstructorEmail(String email);

    boolean existsByIdAndInstructorEmail(long id, String email);

    List<CourseJpaEntity> findByCodeIn(Collection<String> codes);
}
