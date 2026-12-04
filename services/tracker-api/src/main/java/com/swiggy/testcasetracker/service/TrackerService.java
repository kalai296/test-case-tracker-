package com.swiggy.testcasetracker.service;

import com.swiggy.testcasetracker.domain.AutomatedTestEntity;
import com.swiggy.testcasetracker.domain.ManualTcEntity;
import com.swiggy.testcasetracker.domain.MappingRowEntity;
import com.swiggy.testcasetracker.domain.WorkbookEntity;
import com.swiggy.testcasetracker.repo.AutomatedTestRepository;
import com.swiggy.testcasetracker.repo.ManualTcRepository;
import com.swiggy.testcasetracker.repo.MappingRowRepository;
import com.swiggy.testcasetracker.repo.WorkbookRepository;
import com.swiggy.testcasetracker.web.MergedTrackerResponse;
import com.swiggy.testcasetracker.web.MergedTrackerResponse.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrackerService {

    private final WorkbookRepository workbooks;
    private final ManualTcRepository manualTc;
    private final AutomatedTestRepository automated;
    private final MappingRowRepository mapping;

    public TrackerService(
            WorkbookRepository workbooks,
            ManualTcRepository manualTc,
            AutomatedTestRepository automated,
            MappingRowRepository mapping) {
        this.workbooks = workbooks;
        this.manualTc = manualTc;
        this.automated = automated;
        this.mapping = mapping;
    }

    @Cacheable(cacheNames = "mergedTracker", key = "'all'")
    @Transactional(readOnly = true)
    public MergedTrackerResponse loadMerged() {
        List<WorkbookEntity> books = workbooks.findAll();
        List<ManualDto> manual = new ArrayList<>();
        List<AutomatedDto> auto = new ArrayList<>();
        List<MappingDto> map = new ArrayList<>();
        Map<String, WorkbookCounts> per = new LinkedHashMap<>();
        List<String> names = new ArrayList<>();

        for (WorkbookEntity wb : books) {
            names.add(wb.getName());
            List<ManualTcEntity> mRows = manualTc.findByWorkbookId(wb.getId());
            List<AutomatedTestEntity> aRows = automated.findByWorkbookId(wb.getId());
            List<MappingRowEntity> mapRows = mapping.findByWorkbookId(wb.getId());
            per.put(wb.getName(), new WorkbookCounts(mRows.size(), aRows.size(), mapRows.size()));
            for (ManualTcEntity m : mRows) {
                manual.add(new ManualDto(
                        m.getTcId(),
                        m.getModule(),
                        m.getTitle(),
                        m.getAutomationDecision(),
                        m.getPriority(),
                        wb.getName()));
            }
            for (AutomatedTestEntity a : aRows) {
                auto.add(new AutomatedDto(a.getAutoId(), a.getName(), a.getScriptPath(), wb.getName()));
            }
            for (MappingRowEntity r : mapRows) {
                map.add(new MappingDto(r.getAutoId(), r.getTcId(), r.getChecks(), wb.getName()));
            }
        }
        return new MergedTrackerResponse(manual, auto, map, names, per, true);
    }

    @CacheEvict(cacheNames = "mergedTracker", allEntries = true)
    @Transactional
    public WorkbookEntity ensureWorkbook(String name) {
        return workbooks
                .findByName(name)
                .orElseGet(() -> {
                    WorkbookEntity w = new WorkbookEntity();
                    w.setName(name);
                    return workbooks.save(w);
                });
    }

    @CacheEvict(cacheNames = "mergedTracker", allEntries = true)
    @Transactional
    public ManualTcEntity addManual(String workbookName, ManualTcEntity row) {
        WorkbookEntity wb = ensureWorkbook(workbookName);
        row.setWorkbookId(wb.getId());
        return manualTc.save(row);
    }
}