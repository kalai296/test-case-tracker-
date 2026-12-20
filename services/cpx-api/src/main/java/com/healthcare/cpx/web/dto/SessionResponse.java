package com.healthcare.cpx.web.dto;

import java.util.List;

public record SessionResponse(
        String sessionId,
        String appointmentId,
        String patientId,
        String status,
        List<TaskView> tasks,
        String lastUpdatedAt) {}