package com.eventms.dto.request;

import jakarta.validation.constraints.NotBlank;

public class QrPassPdfRequest {

    @NotBlank(message = "QR token is required")
    private String qrToken;

    public String getQrToken() {
        return qrToken;
    }

    public void setQrToken(String qrToken) {
        this.qrToken = qrToken;
    }
}

