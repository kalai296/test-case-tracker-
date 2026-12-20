package com.healthcare.cpx.web.dto;

import java.util.List;

public record ReadinessResponse(
        String appointmentId,
        String readinessStatus,
        List<String> completedTasks,
        List<String> pendingTasks,
        List<String> exceptions,
        String lastUpdatedAt) {}