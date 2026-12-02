package com.eventms.repository;

import com.eventms.entity.QrToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QrTokenRepository extends JpaRepository<QrToken, Long> {

    Optional<QrToken> findByTokenHashAndActiveTrue(String tokenHash);

    Optional<QrToken> findByRegistrationId(Long registrationId);

    boolean existsByTokenHash(String tokenHash);
}

