package com.swiggy.testcasetracker.web;

import java.util.List;
import java.util.Map;

public record MergedTrackerResponse(
        List<ManualDto> manual,
        List<AutomatedDto> automated,
        List<MappingDto> mapping,
        List<String> workbooks,
        Map<String, WorkbookCounts> perWorkbook,
        boolean merged
) {
    public record ManualDto(
            String id,
            String module,
            String story,
            String title,
            String preconditions,
            String steps,
            String expected,
            String priority,
            String type,
            String decision,
            String owner,
            String notes,
            String sourceWorkbook
    ) {}

    public record AutomatedDto(
            String id,
            String name,
            String framework,
            String path,
            String tag,
            String level,
            String lastResult,
            String lastRunDate,
            String owner,
            String notes,
            String sourceWorkbook
    ) {}

    public record MappingDto(String autoId, String tcId, String checks, String sourceWorkbook) {}

    public record WorkbookCounts(int manual, int automated, int mapping) {}
}
