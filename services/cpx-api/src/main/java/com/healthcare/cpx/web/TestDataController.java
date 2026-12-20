package com.healthcare.cpx.web;

import com.healthcare.cpx.config.CpxProperties;
import com.healthcare.cpx.domain.AppointmentEntity;
import com.healthcare.cpx.repo.AppointmentRepository;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Synthetic appointments for automation only (disabled when {@code cpx.test-endpoints-enabled=false}). */
@RestController
@RequestMapping("/clinical-patient-experience/v1/test")
@ConditionalOnProperty(prefix = "cpx", name = "test-endpoints-enabled", havingValue = "true")
public class TestDataController {

    private final AppointmentRepository appointments;

    public TestDataController(AppointmentRepository appointments) {
        this.appointments = appointments;
    }

    public record CreateAppointmentRequest(
            @NotBlank String patientId, LocalDate patientDob, @NotBlank String visitType) {}

    @PostMapping("/appointments")
    public Map<String, Object> create(@RequestBody CreateAppointmentRequest body) {
        String id = "apt-" + UUID.randomUUID().toString().substring(0, 8);
        AppointmentEntity appt = new AppointmentEntity();
        appt.setId(id);
        appt.setPatientId(body.patientId());
        appt.setPatientDob(body.patientDob() != null ? body.patientDob() : LocalDate.of(1990, 1, 15));
        appt.setVisitType(body.visitType());
        appt.setStatus("CONFIRMED");
        appointments.save(appt);
        return Map.of("appointmentId", id, "status", "CONFIRMED");
    }
}