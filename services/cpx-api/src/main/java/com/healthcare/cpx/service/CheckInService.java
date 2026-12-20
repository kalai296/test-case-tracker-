package com.healthcare.cpx.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.cpx.config.CpxProperties;
import com.healthcare.cpx.domain.AppointmentEntity;
import com.healthcare.cpx.domain.AuditEventEntity;
import com.healthcare.cpx.domain.CheckInSessionEntity;
import com.healthcare.cpx.domain.CheckInTaskEntity;
import com.healthcare.cpx.domain.SessionStatus;
import com.healthcare.cpx.domain.TaskStatus;
import com.healthcare.cpx.domain.TaskType;
import com.healthcare.cpx.repo.AppointmentRepository;
import com.healthcare.cpx.repo.AuditEventRepository;
import com.healthcare.cpx.repo.CheckInSessionRepository;
import com.healthcare.cpx.repo.CheckInTaskRepository;
import com.healthcare.cpx.web.dto.ReadinessResponse;
import com.healthcare.cpx.web.dto.SessionResponse;
import com.healthcare.cpx.web.dto.TaskView;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckInService {

    private static final EnumSet<TaskType> REQUIRED = EnumSet.allOf(TaskType.class);

    private final AppointmentRepository appointments;
    private final CheckInSessionRepository sessions;
    private final CheckInTaskRepository tasks;
    private final AuditEventRepository audit;
    private final CpxProperties props;
    private final ObjectMapper json;

    public CheckInService(
            AppointmentRepository appointments,
            CheckInSessionRepository sessions,
            CheckInTaskRepository tasks,
            AuditEventRepository audit,
            CpxProperties props,
            ObjectMapper json) {
        this.appointments = appointments;
        this.sessions = sessions;
        this.tasks = tasks;
        this.audit = audit;
        this.props = props;
        this.json = json;
    }

    @Transactional
    public SessionResponse createSession(String appointmentId) {
        AppointmentEntity appt = appointments
                .findById(appointmentId)
                .orElseThrow(() -> new NoSuchElementException("appointment not found"));
        if (!"CONFIRMED".equalsIgnoreCase(appt.getStatus())) {
            throw new IllegalArgumentException("appointment must be CONFIRMED");
        }
        if (!props.eligibleVisitTypes().contains(appt.getVisitType())) {
            throw new IllegalArgumentException("visit type not eligible for check-in");
        }

        String sessionId = "cis-" + UUID.randomUUID();
        CheckInSessionEntity session = new CheckInSessionEntity();
        session.setId(sessionId);
        session.setAppointmentId(appt.getId());
        session.setPatientId(appt.getPatientId());
        session.setStatus(SessionStatus.INVITED);
        session.setOtpCode(props.demoOtp());
        sessions.save(session);

        for (TaskType type : TaskType.values()) {
            CheckInTaskEntity task = new CheckInTaskEntity();
            task.setId(sessionId + "-" + type.name().toLowerCase());
            task.setSessionId(sessionId);
            task.setTaskType(type);
            task.setStatus(TaskStatus.PENDING);
            tasks.save(task);
        }

        audit(sessionId, appt.getId(), "CHECKIN_SESSION_INVITED", "invite sent");
        return toSessionResponse(session);
    }

    @Transactional(readOnly = true)
    public SessionResponse getSession(String sessionId) {
        CheckInSessionEntity session = loadSession(sessionId);
        return toSessionResponse(session);
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public SessionResponse verify(String sessionId, LocalDate dateOfBirth, String otp) {
        CheckInSessionEntity session = loadSession(sessionId);
        if (session.getStatus() == SessionStatus.LOCKED) {
            throw new IllegalArgumentException("session locked");
        }
        AppointmentEntity appt = appointments
                .findById(session.getAppointmentId())
                .orElseThrow();

        if (!appt.getPatientDob().equals(dateOfBirth) || !session.getOtpCode().equals(otp)) {
            session.setFailedOtpAttempts(session.getFailedOtpAttempts() + 1);
            session.touch();
            if (session.getFailedOtpAttempts() >= props.maxOtpAttempts()) {
                session.setStatus(SessionStatus.LOCKED);
                audit(sessionId, appt.getId(), "CHECKIN_AUTH_LOCKOUT", "identity lockout");
            }
            sessions.save(session);
            throw new IllegalArgumentException("invalid date of birth or one-time code");
        }

        session.setStatus(SessionStatus.IN_PROGRESS);
        session.touch();
        sessions.save(session);
        audit(sessionId, appt.getId(), "CHECKIN_AUTH_SUCCESS", null);
        refreshCompletion(session);
        return toSessionResponse(session);
    }

    @Transactional
    public SessionResponse updateTask(String sessionId, String taskId, String payloadJson) {
        CheckInSessionEntity session = loadSession(sessionId);
        if (session.getStatus() == SessionStatus.LOCKED) {
            throw new IllegalArgumentException("session locked");
        }
        if (session.getStatus() == SessionStatus.INVITED) {
            throw new IllegalArgumentException("verify identity before completing tasks");
        }

        CheckInTaskEntity task = tasks.findBySessionIdAndId(sessionId, taskId)
                .orElseThrow(() -> new NoSuchElementException("task not found"));

        if (task.getTaskType() == TaskType.MEDICATIONS && payloadJson != null && !payloadJson.isBlank()) {
            payloadJson = wrapPatientReported(payloadJson);
        }

        task.setPayload(payloadJson);
        task.setStatus(TaskStatus.COMPLETE);
        tasks.save(task);
        session.touch();
        sessions.save(session);
        audit(sessionId, session.getAppointmentId(), "CHECKIN_TASK_COMPLETED", task.getTaskType().name());
        refreshCompletion(session);
        return toSessionResponse(loadSession(sessionId));
    }

    @Transactional
    public SessionResponse complete(String sessionId) {
        CheckInSessionEntity session = loadSession(sessionId);
        refreshCompletion(session);
        session = loadSession(sessionId);
        if (session.getStatus() != SessionStatus.READY) {
            throw new IllegalArgumentException("required tasks incomplete");
        }
        audit(sessionId, session.getAppointmentId(), "CHECKIN_SESSION_READY", null);
        return toSessionResponse(session);
    }

    @Transactional(readOnly = true)
    public ReadinessResponse readiness(String appointmentId) {
        appointments.findById(appointmentId).orElseThrow(() -> new NoSuchElementException("appointment not found"));
        CheckInSessionEntity session = sessions.findFirstByAppointmentIdOrderByCreatedAtDesc(appointmentId)
                .orElse(null);
        if (session == null) {
            return new ReadinessResponse(
                    appointmentId,
                    "NOT_STARTED",
                    List.of(),
                    REQUIRED.stream().map(Enum::name).toList(),
                    List.of(),
                    null);
        }

        List<CheckInTaskEntity> taskRows = tasks.findBySessionId(session.getId());
        List<String> done = new ArrayList<>();
        List<String> pending = new ArrayList<>();
        for (TaskType type : REQUIRED) {
            boolean complete = taskRows.stream()
                    .anyMatch(t -> t.getTaskType() == type && t.getStatus() == TaskStatus.COMPLETE);
            if (complete) done.add(type.name());
            else pending.add(type.name());
        }

        String readiness = mapReadiness(session.getStatus(), pending.isEmpty());
        List<String> exceptions = new ArrayList<>();
        if (session.getStatus() == SessionStatus.LOCKED) {
            exceptions.add("IDENTITY_LOCKOUT");
        }

        return new ReadinessResponse(
                appointmentId, readiness, done, pending, exceptions, session.getUpdatedAt().toString());
    }

    @Transactional(readOnly = true)
    public List<ReadinessResponse> staffQueue() {
        return appointments.findAll().stream()
                .map(a -> readiness(a.getId()))
                .filter(r -> !"NOT_STARTED".equals(r.readinessStatus()))
                .toList();
    }

    private void refreshCompletion(CheckInSessionEntity session) {
        List<CheckInTaskEntity> taskRows = tasks.findBySessionId(session.getId());
        boolean allDone = REQUIRED.stream().allMatch(type -> taskRows.stream()
                .anyMatch(t -> t.getTaskType() == type && t.getStatus() == TaskStatus.COMPLETE));
        if (session.getStatus() == SessionStatus.LOCKED) {
            return;
        }
        if (allDone) {
            session.setStatus(SessionStatus.READY);
        } else if (session.getStatus() == SessionStatus.IN_PROGRESS || session.getStatus() == SessionStatus.READY) {
            session.setStatus(SessionStatus.INCOMPLETE);
        }
        session.touch();
        sessions.save(session);
    }

    private String mapReadiness(SessionStatus status, boolean allDone) {
        if (status == SessionStatus.LOCKED) return "LOCKED";
        if (status == SessionStatus.READY || allDone) return "READY";
        if (status == SessionStatus.INVITED) return "INVITED";
        return "INCOMPLETE";
    }

    private CheckInSessionEntity loadSession(String sessionId) {
        return sessions.findById(sessionId).orElseThrow(() -> new NoSuchElementException("session not found"));
    }

    private SessionResponse toSessionResponse(CheckInSessionEntity session) {
        List<TaskView> views = tasks.findBySessionId(session.getId()).stream()
                .map(t -> new TaskView(t.getId(), t.getTaskType().name(), t.getStatus().name(), t.getPayload()))
                .toList();
        return new SessionResponse(
                session.getId(),
                session.getAppointmentId(),
                session.getPatientId(),
                session.getStatus().name(),
                views,
                session.getUpdatedAt().toString());
    }

    private void audit(String sessionId, String appointmentId, String type, String detail) {
        audit.save(AuditEventEntity.of(type, sessionId, appointmentId, detail));
    }

    private String wrapPatientReported(String payloadJson) {
        try {
            var node = json.readTree(payloadJson);
            if (node.isObject()) {
                ((com.fasterxml.jackson.databind.node.ObjectNode) node).put("source", "PATIENT_REPORTED");
                return json.writeValueAsString(node);
            }
        } catch (JsonProcessingException ignored) {
            /* fall through */
        }
        return "{\"value\":" + json.valueToTree(payloadJson) + ",\"source\":\"PATIENT_REPORTED\"}";
    }
}