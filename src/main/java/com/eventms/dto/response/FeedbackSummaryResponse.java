package com.eventms.dto.response;

import java.util.List;

public class FeedbackSummaryResponse {

    private Long eventId;
    private String eventName;
    private long totalResponses;
    private double averageRating;
    private List<FeedbackResponse> feedbackList;

    public FeedbackSummaryResponse(
            Long eventId,
            String eventName,
            long totalResponses,
            double averageRating,
            List<FeedbackResponse> feedbackList) {
        this.eventId = eventId;
        this.eventName = eventName;
        this.totalResponses = totalResponses;
        this.averageRating = averageRating;
        this.feedbackList = feedbackList;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public long getTotalResponses() {
        return totalResponses;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public List<FeedbackResponse> getFeedbackList() {
        return feedbackList;
    }
}

