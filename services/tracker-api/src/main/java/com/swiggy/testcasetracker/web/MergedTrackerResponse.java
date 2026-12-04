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
            String title,
            String decision,
            String priority,
            String sourceWorkbook
    ) {}

    public record AutomatedDto(String id, String name, String path, String sourceWorkbook) {}

    public record MappingDto(String autoId, String tcId, String checks, String sourceWorkbook) {}

    public record WorkbookCounts(int manual, int automated, int mapping) {}
}