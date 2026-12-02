package com.eventms.dto.request;

import jakarta.validation.constraints.NotBlank;

public class QrScanRequest {

    @NotBlank(message = "QR token is required")
    private String qrToken;

    private Long eventId;

    public String getQrToken() {
        return qrToken;
    }

    public void setQrToken(String qrToken) {
        this.qrToken = qrToken;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }
}

