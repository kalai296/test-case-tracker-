package com.swiggy.testcasetracker.web;

import com.swiggy.testcasetracker.web.MergedTrackerResponse.AutomatedDto;
import com.swiggy.testcasetracker.web.MergedTrackerResponse.ManualDto;
import com.swiggy.testcasetracker.web.MergedTrackerResponse.MappingDto;
import java.util.List;

/** Request/response body for a single workbook (or the merged set on PUT). Null lists mean empty. */
public record TrackerPayload(List<ManualDto> manual, List<AutomatedDto> automated, List<MappingDto> mapping) {

    public TrackerPayload {
        manual = manual == null ? List.of() : manual;
        automated = automated == null ? List.of() : automated;
        mapping = mapping == null ? List.of() : mapping;
    }

    public static TrackerPayload empty() {
        return new TrackerPayload(List.of(), List.of(), List.of());
    }
}
