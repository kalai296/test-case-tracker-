package com.swiggy.testcasetracker.repo;

import com.swiggy.testcasetracker.domain.AutomatedTestEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AutomatedTestRepository extends JpaRepository<AutomatedTestEntity, Long> {
    List<AutomatedTestEntity> findByWorkbookId(Long workbookId);
}