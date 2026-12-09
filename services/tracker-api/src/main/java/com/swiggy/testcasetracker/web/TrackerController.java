package com.swiggy.testcasetracker.web;

import com.swiggy.testcasetracker.domain.ManualTcEntity;
import com.swiggy.testcasetracker.service.Taxonomy;
import com.swiggy.testcasetracker.service.TrackerService;
import com.swiggy.testcasetracker.service.TrackerService.Counts;
import com.swiggy.testcasetracker.service.TrackerService.ImportResult;
import com.swiggy.testcasetracker.service.TrackerService.ScopeCounts;
import com.swiggy.testcasetracker.service.WorkbookNames;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class TrackerController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final TrackerService tracker;

    public TrackerController(TrackerService tracker) {
        this.tracker = tracker;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "ok", true,
                "apiVersion", 5,
                "product", "test-case-tracker",
                "storage", "postgresql",
                "features", List.of(
                        "import-xlsx", "tracker-merged", "multi-workbook-import", "app-import-export",
                        "workbook-delete"));
    }

    @GetMapping("/meta")
    public Map<String, Object> meta() {
        List<String> books = tracker.workbookNames();
        String defaultWorkbook = books.contains(WorkbookNames.DEFAULT_WORKBOOK)
                ? WorkbookNames.DEFAULT_WORKBOOK
                : (books.isEmpty() ? WorkbookNames.DEFAULT_WORKBOOK : books.get(0));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("apps", Taxonomy.APP_CODES.stream()
                .map(c -> Map.of("code", c, "label", Taxonomy.APP_LABEL.get(c)))
                .toList());
        out.put("subCategories", List.of("Feature"));
        out.put("priorities", List.of("High", "Medium", "Low"));
        out.put("defaultWorkbook", defaultWorkbook);
        out.put("workbooks", books);
        return out;
    }

    // ------------------------------------------------------------ workbooks

    @GetMapping("/workbooks")
    public Map<String, Object> workbooks() {
        return Map.of("workbooks", tracker.workbookNames(), "defaultWorkbook", WorkbookNames.DEFAULT_WORKBOOK);
    }

    /** One row per workbook with row counts, for the workbook list UI. */
    @GetMapping("/workbooks/summary")
    public List<TrackerService.WorkbookSummary> workbookSummaries() {
        return tracker.workbookSummaries();
    }

    @DeleteMapping("/workbooks/{name:.+}")
    public Map<String, Object> removeWorkbook(@PathVariable String name) {
        String deleted = tracker.deleteWorkbook(name);
        return Map.of("ok", true, "deleted", deleted, "workbooks", tracker.workbookNames());
    }

    @DeleteMapping("/workbooks")
    public Map<String, Object> removeAllWorkbooks() {
        List<String> removed = tracker.deleteAllWorkbooks();
        return Map.of("ok", true, "deleted", removed, "workbooks", tracker.workbookNames());
    }

    @GetMapping("/workbooks/{name:.+}/tracker")
    public TrackerPayload workbookTracker(@PathVariable String name) {
        return tracker.loadWorkbook(name);
    }

    @PutMapping("/workbooks/{name:.+}/tracker")
    public Map<String, Object> putWorkbookTracker(@PathVariable String name, @RequestBody TrackerPayload body) {
        Counts c = tracker.saveWorkbook(name, body);
        return Map.of("ok", true, "counts", c);
    }

    @GetMapping("/workbooks/{name:.+}/export-xlsx")
    public ResponseEntity<byte[]> exportWorkbook(@PathVariable String name) {
        return xlsx(tracker.exportWorkbook(name), WorkbookNames.normalize(name));
    }

    // --------------------------------------------------------------- merged

    @GetMapping("/tracker/merged")
    public MergedTrackerResponse merged() {
        return tracker.loadMerged();
    }

    /** Paginated listing of rows (manual / automated / mapping) with optional workbook, taxonomy, search, and lens filters. */
    @GetMapping("/tracker/rows")
    public PagedRowsResponse<?> rows(
            @RequestParam(defaultValue = "manual") String tab,
            @RequestParam(defaultValue = "") String workbook,
            @RequestParam(defaultValue = "all") String app,
            @RequestParam(defaultValue = "all") String flow,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String lens,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size) {
        boolean single = workbook != null && !workbook.isBlank() && !workbook.equals("__all__");
        TrackerPayload source;
        if (single) {
            source = tracker.loadWorkbook(workbook);
        } else {
            MergedTrackerResponse m = tracker.loadMerged();
            source = new TrackerPayload(m.manual(), m.automated(), m.mapping());
        }
        return tracker.paginateRows(source, single, tab, app, flow, q, lens, page, size);
    }

    @PutMapping("/tracker/merged")
    public Map<String, Object> putMerged(@RequestBody TrackerPayload body) {
        List<String> written = tracker.saveMerged(body);
        MergedTrackerResponse merged = tracker.loadMerged();
        return Map.of(
                "ok", true,
                "written", written,
                "counts", new Counts(merged.manual().size(), merged.automated().size(), merged.mapping().size()));
    }

    // ------------------------------------------------------- import / export

    @PostMapping("/import-xlsx")
    public Map<String, Object> importXlsx(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "replace", defaultValue = "false") String replace,
            @RequestParam(value = "app", defaultValue = "") String app)
            throws IOException {
        boolean doReplace = List.of("1", "true", "yes", "on").contains(replace.trim().toLowerCase());
        ImportResult r = tracker.importUpload(file.getOriginalFilename(), file.getBytes(), doReplace, app);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ok", true);
        out.put("workbook", r.workbook());
        out.put("counts", r.counts());
        out.put("source", r.app() != null ? "app-import" : "import");
        if (r.app() != null) out.put("app", r.app());
        return out;
    }

    @GetMapping("/apps/{app}/export-xlsx")
    public ResponseEntity<byte[]> exportApp(@PathVariable String app) {
        String code = TrackerService.requireApp(app);
        return xlsx(tracker.exportApp(code), code + "-tracker.xlsx");
    }

    @GetMapping("/apps/{app}/data-scope")
    public Map<String, Object> previewScope(@PathVariable String app, @RequestParam(defaultValue = "") String feature) {
        ScopeCounts c = tracker.previewScope(app, feature);
        return scopeBody(app, feature, "counts", c);
    }

    @DeleteMapping("/apps/{app}/data-scope")
    public Map<String, Object> deleteScope(@PathVariable String app, @RequestParam(defaultValue = "") String feature) {
        ScopeCounts c = tracker.deleteScope(app, feature);
        Map<String, Object> out = scopeBody(app, feature, "deleted", c);
        out.put("ok", true);
        return out;
    }

    private static Map<String, Object> scopeBody(String app, String feature, String key, ScopeCounts c) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("app", TrackerService.requireApp(app));
        out.put("feature", feature == null || feature.isBlank() ? null : feature.trim());
        out.put(key, c);
        return out;
    }

    private static ResponseEntity<byte[]> xlsx(byte[] body, String filename) {
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(body);
    }

    // ----------------------------------------------------- single-row create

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
