package com.swiggy.testcasetracker.repo;

import com.swiggy.testcasetracker.domain.WorkbookEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkbookRepository extends JpaRepository<WorkbookEntity, Long> {
    Optional<WorkbookEntity> findByName(String name);
}