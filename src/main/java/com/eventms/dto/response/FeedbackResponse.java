package com.eventms.dto.response;

import com.eventms.entity.Feedback;

import java.time.LocalDateTime;

public class FeedbackResponse {

    private Long id;
    private String registrationCode;
    private String participantName;
    private Integer rating;
    private String comments;
    private LocalDateTime submittedAt;

    public FeedbackResponse(
            Long id,
            String registrationCode,
            String participantName,
            Integer rating,
            String comments,
            LocalDateTime submittedAt) {
        this.id = id;
        this.registrationCode = registrationCode;
        this.participantName = participantName;
        this.rating = rating;
        this.comments = comments;
        this.submittedAt = submittedAt;
    }

    public static FeedbackResponse fromEntity(Feedback fb) {
        return new FeedbackResponse(
            fb.getId(),
            fb.getRegistration().getRegistrationCode(),
            fb.getRegistration().getParticipantName(),
            fb.getRating(),
            fb.getComments(),
            fb.getSubmittedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public String getRegistrationCode() {
        return registrationCode;
    }

    public String getParticipantName() {
        return participantName;
    }

    public Integer getRating() {
        return rating;
    }

    public String getComments() {
        return comments;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }
}

