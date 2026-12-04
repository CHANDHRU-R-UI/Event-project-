package com.eventms.repository;

import com.eventms.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    boolean existsByRegistrationId(Long registrationId);

    Optional<Attendance> findByRegistrationId(Long registrationId);

    List<Attendance> findByRegistrationEventIdOrderByCheckInTimeDesc(Long eventId);

    long countByRegistrationEventId(Long eventId);

    long countByCheckedInById(Long checkedInById);
}

