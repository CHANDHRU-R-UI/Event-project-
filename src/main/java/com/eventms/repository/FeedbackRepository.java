package com.eventms.repository;

import com.eventms.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    boolean existsByRegistrationId(Long registrationId);

    List<Feedback> findByRegistrationEventIdOrderBySubmittedAtDesc(Long eventId);
}

