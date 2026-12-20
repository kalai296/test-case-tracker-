package com.healthcare.cpx.web;

import com.healthcare.cpx.service.CheckInService;
import com.healthcare.cpx.web.dto.ReadinessResponse;
import com.healthcare.cpx.web.dto.SessionResponse;
import com.healthcare.cpx.web.dto.TaskUpdateRequest;
import com.healthcare.cpx.web.dto.VerifyRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/clinical-patient-experience/v1")
public class CheckInController {

    private final CheckInService checkIn;

    public CheckInController(CheckInService checkIn) {
        this.checkIn = checkIn;
    }

    @PostMapping("/appointments/{appointmentId}/check-in-sessions")
    public SessionResponse createSession(@PathVariable String appointmentId) {
        return checkIn.createSession(appointmentId);
    }

    @GetMapping("/check-in-sessions/{sessionId}")
    public SessionResponse getSession(@PathVariable String sessionId) {
        return checkIn.getSession(sessionId);
    }

    @PostMapping("/check-in-sessions/{sessionId}/verify")
    public SessionResponse verify(@PathVariable String sessionId, @Valid @RequestBody VerifyRequest body) {
        return checkIn.verify(sessionId, body.dateOfBirth(), body.otp());
    }

    @PatchMapping("/check-in-sessions/{sessionId}/tasks/{taskId}")
    public SessionResponse updateTask(
            @PathVariable String sessionId,
            @PathVariable String taskId,
            @RequestBody TaskUpdateRequest body) {
        return checkIn.updateTask(sessionId, taskId, body != null ? body.payload() : null);
    }

    @PostMapping("/check-in-sessions/{sessionId}/complete")
    public SessionResponse complete(@PathVariable String sessionId) {
        return checkIn.complete(sessionId);
    }

    @GetMapping("/appointments/{appointmentId}/readiness")
    public ReadinessResponse readiness(@PathVariable String appointmentId) {
        return checkIn.readiness(appointmentId);
    }

    @GetMapping("/staff/readiness-queue")
    public List<ReadinessResponse> staffQueue() {
        return checkIn.staffQueue();
    }
}