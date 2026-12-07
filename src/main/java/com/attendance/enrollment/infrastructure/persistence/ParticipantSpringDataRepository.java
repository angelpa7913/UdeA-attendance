package com.attendance.enrollment.infrastructure.persistence;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ParticipantSpringDataRepository extends JpaRepository<ParticipantJpaEntity, Long> {

    List<ParticipantJpaEntity> findByEmailIn(Collection<String> emails);
}
