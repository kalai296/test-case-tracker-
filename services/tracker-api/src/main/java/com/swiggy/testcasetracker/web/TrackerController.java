package com.swiggy.testcasetracker.web;

import com.swiggy.testcasetracker.domain.ManualTcEntity;
import com.swiggy.testcasetracker.service.TrackerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TrackerController {

    private final TrackerService tracker;

    public TrackerController(TrackerService tracker) {
        this.tracker = tracker;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "ok", true,
                "apiVersion", 1,
                "product", "test-case-tracker",
                "storage", "postgresql");
    }

    @GetMapping("/meta")
    public Map<String, Object> meta() {
        return Map.of(
                "apps",
                List.of(
                        Map.of("code", "food", "label", "Food"),
                        Map.of("code", "do", "label", "DO"),
                        Map.of("code", "im", "label", "IM"),
                        Map.of("code", "portal", "label", "Portal"),
                        Map.of("code", "toing", "label", "Toing"),
                        Map.of("code", "cg", "label", "CG")));
    }

    @GetMapping("/tracker/merged")
    public MergedTrackerResponse merged() {
        return tracker.loadMerged();
    }

    public record CreateManualRequest(
            @NotBlank String workbook,
            @NotBlank String tcId,
            @NotBlank String title,
            String module,
            String decision) {}

    @PostMapping("/manual")
    @ResponseStatus(HttpStatus.CREATED)
    public ManualTcEntity createManual(@Valid @RequestBody CreateManualRequest body) {
        ManualTcEntity row = new ManualTcEntity();
        row.setTcId(body.tcId());
        row.setTitle(body.title());
        row.setModule(body.module() != null ? body.module() : "");
        row.setAutomationDecision(body.decision() != null ? body.decision() : "");
        return tracker.addManual(body.workbook(), row);
    }
}