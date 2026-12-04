package com.swiggy.testcasetracker.repo;

import com.swiggy.testcasetracker.domain.MappingRowEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MappingRowRepository extends JpaRepository<MappingRowEntity, Long> {
    List<MappingRowEntity> findByWorkbookId(Long workbookId);
}