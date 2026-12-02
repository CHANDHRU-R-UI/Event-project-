package com.eventms.dto.request;

import jakarta.validation.constraints.NotBlank;

public class ReissueQrRequest {

    @NotBlank(message = "Registered email or mobile number is required")
    private String verification;

    public String getVerification() {
        return verification;
    }

    public void setVerification(String verification) {
        this.verification = verification;
    }
}

