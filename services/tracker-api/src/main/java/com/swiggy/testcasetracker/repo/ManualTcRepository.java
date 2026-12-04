package com.swiggy.testcasetracker.repo;

import com.swiggy.testcasetracker.domain.ManualTcEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ManualTcRepository extends JpaRepository<ManualTcEntity, Long> {
    List<ManualTcEntity> findByWorkbookId(Long workbookId);
}