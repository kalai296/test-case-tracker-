package com.healthcare.cpx.repo;

import com.healthcare.cpx.domain.CheckInSessionEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CheckInSessionRepository extends JpaRepository<CheckInSessionEntity, String> {

    List<CheckInSessionEntity> findByAppointmentIdOrderByCreatedAtDesc(String appointmentId);

    Optional<CheckInSessionEntity> findFirstByAppointmentIdOrderByCreatedAtDesc(String appointmentId);
}