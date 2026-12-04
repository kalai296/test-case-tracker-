package com.swiggy.testcasetracker.repo;

import com.swiggy.testcasetracker.domain.MappingRowEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MappingRowRepository extends JpaRepository<MappingRowEntity, Long> {
    List<MappingRowEntity> findByWorkbookIdOrderByIdAsc(Long workbookId);

    long countByWorkbookId(Long workbookId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from MappingRowEntity e where e.workbookId = :workbookId")
    void deleteAllByWorkbookId(@Param("workbookId") Long workbookId);
}