package com.healthcare.cpx.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cpx")
public record CpxProperties(
        String specId,
        List<String> eligibleVisitTypes,
        int maxOtpAttempts,
        String demoOtp,
        boolean testEndpointsEnabled) {}