package com.healthcare.cpx.repo;

import com.healthcare.cpx.domain.AppointmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<AppointmentEntity, String> {}