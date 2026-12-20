package com.healthcare.cpx.repo;

import com.healthcare.cpx.domain.CheckInTaskEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CheckInTaskRepository extends JpaRepository<CheckInTaskEntity, String> {

    List<CheckInTaskEntity> findBySessionId(String sessionId);

    Optional<CheckInTaskEntity> findBySessionIdAndId(String sessionId, String taskId);
}