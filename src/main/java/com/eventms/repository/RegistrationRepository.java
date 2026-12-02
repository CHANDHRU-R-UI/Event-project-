package com.eventms.repository;

import com.eventms.entity.Registration;
import com.eventms.entity.enums.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    long countByEventIdAndRegistrationStatus(Long eventId, RegistrationStatus status);

    boolean existsByEventIdAndEmailIgnoreCase(Long eventId, String email);

    boolean existsByEventIdAndMobile(Long eventId, String mobile);

    boolean existsByRegistrationCode(String registrationCode);

    Optional<Registration> findByRegistrationCodeIgnoreCase(String registrationCode);

    Optional<Registration> findByEventIdAndRegistrationCodeIgnoreCase(Long eventId, String registrationCode);

    Optional<Registration> findByEventIdAndMobile(Long eventId, String mobile);

    List<Registration> findByEventIdOrderByRegistrationTimeDesc(Long eventId);
}

