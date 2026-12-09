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
import com.swiggy.testcasetracker.web.MergedTrackerResponse.AutomatedDto;
import com.swiggy.testcasetracker.web.MergedTrackerResponse.ManualDto;
import com.swiggy.testcasetracker.web.MergedTrackerResponse.MappingDto;
import com.swiggy.testcasetracker.web.MergedTrackerResponse.WorkbookCounts;
import com.swiggy.testcasetracker.web.PagedRowsResponse;
import com.swiggy.testcasetracker.web.TrackerPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrackerService {

    public record Counts(int manual, int automated, int mapping) {}

    public record ImportResult(String workbook, Counts counts, String app) {}

    public record WorkbookSummary(String name, int manual, int automated, int mapping, java.time.Instant createdAt) {}

    public record ScopeCounts(int manual, int mapping, int automated) {}

    private record Key(String id, String workbook) {}

    private final WorkbookRepository workbooks;
    private final ManualTcRepository manualTc;
    private final AutomatedTestRepository automated;
    private final MappingRowRepository mapping;
    private final XlsxIo xlsx;

    public TrackerService(
            WorkbookRepository workbooks,
            ManualTcRepository manualTc,
            AutomatedTestRepository automated,
            MappingRowRepository mapping,
            XlsxIo xlsx) {
        this.workbooks = workbooks;
        this.manualTc = manualTc;
        this.automated = automated;
        this.mapping = mapping;
        this.xlsx = xlsx;
    }

    // ------------------------------------------------------------------ reads

    @Transactional(readOnly = true)
    public List<String> workbookNames() {
        return workbooks.findAll(Sort.by("name")).stream().map(WorkbookEntity::getName).toList();
    }

    @Transactional(readOnly = true)
    public List<WorkbookSummary> workbookSummaries() {
        return workbooks.findAll(Sort.by("name")).stream()
                .map(wb -> new WorkbookSummary(
                        wb.getName(),
                        (int) manualTc.countByWorkbookId(wb.getId()),
                        (int) automated.countByWorkbookId(wb.getId()),
                        (int) mapping.countByWorkbookId(wb.getId()),
                        wb.getCreatedAt()))
                .toList();
    }

    @Cacheable(cacheNames = "mergedTracker", key = "'all'")
    @Transactional(readOnly = true)
    public MergedTrackerResponse loadMerged() {
        return buildMerged();
    }

    private MergedTrackerResponse buildMerged() {
        List<ManualDto> manual = new ArrayList<>();
        List<AutomatedDto> auto = new ArrayList<>();
        List<MappingDto> map = new ArrayList<>();
        Map<String, WorkbookCounts> per = new LinkedHashMap<>();
        List<String> names = new ArrayList<>();

        for (WorkbookEntity wb : workbooks.findAll(Sort.by("name"))) {
            TrackerPayload t = payloadFor(wb);
            names.add(wb.getName());
            per.put(wb.getName(), new WorkbookCounts(t.manual().size(), t.automated().size(), t.mapping().size()));
            manual.addAll(t.manual());
            auto.addAll(t.automated());
            map.addAll(t.mapping());
        }
        return new MergedTrackerResponse(manual, auto, map, names, per, true);
    }

    @Transactional(readOnly = true)
    public TrackerPayload loadWorkbook(String name) {
        WorkbookEntity wb = workbooks
                .findByName(WorkbookNames.normalize(name))
                .orElseThrow(() -> new NoSuchElementException("Workbook not found: " + name));
        return payloadFor(wb);
    }

    private TrackerPayload payloadFor(WorkbookEntity wb) {
        String n = wb.getName();
        List<ManualDto> manual = manualTc.findByWorkbookIdOrderByIdAsc(wb.getId()).stream()
                .map(m -> new ManualDto(
                        m.getTcId(), m.getModule(), m.getStory(), m.getTitle(), m.getPreconditions(), m.getSteps(),
                        m.getExpectedResult(), m.getPriority(), m.getType(), m.getAutomationDecision(),
                        m.getOwner(), m.getNotes(), n))
                .toList();
        List<AutomatedDto> auto = automated.findByWorkbookIdOrderByIdAsc(wb.getId()).stream()
                .map(a -> new AutomatedDto(
                        a.getAutoId(), a.getName(), a.getFramework(), a.getScriptPath(), a.getSuiteTag(),
                        a.getTestLevel(), a.getLastResult(), a.getLastRunDate(), a.getOwner(), a.getNotes(), n))
                .toList();
        List<MappingDto> map = mapping.findByWorkbookIdOrderByIdAsc(wb.getId()).stream()
                .map(r -> new MappingDto(r.getAutoId(), r.getTcId(), r.getChecks(), n))
                .toList();
        return new TrackerPayload(manual, auto, map);
    }

    // ----------------------------------------------------------------- writes

    @CacheEvict(cacheNames = "mergedTracker", allEntries = true)
    @Transactional
    public WorkbookEntity ensureWorkbook(String name) {
        return workbooks.findByName(name).orElseGet(() -> {
            WorkbookEntity w = new WorkbookEntity();
            w.setName(name);
            return workbooks.save(w);
        });
    }

    @CacheEvict(cacheNames = "mergedTracker", allEntries = true)
    @Transactional
    public ManualTcEntity addManual(String workbookName, ManualTcEntity row) {
        WorkbookEntity wb = ensureWorkbook(WorkbookNames.normalize(workbookName));
        row.setWorkbookId(wb.getId());
        return manualTc.save(row);
    }

    /** Replace one workbook's rows. */
    @CacheEvict(cacheNames = "mergedTracker", allEntries = true)
    @Transactional
    public Counts saveWorkbook(String name, TrackerPayload body) {
        String n = WorkbookNames.normalize(name);
        replaceRows(n, body);
        return counts(body);
    }

    /** Split a merged payload back into per-workbook rows (workbooks absent from the payload are emptied). */
    @CacheEvict(cacheNames = "mergedTracker", allEntries = true)
    @Transactional
    public List<String> saveMerged(TrackerPayload body) {
        return writeMerged(body);
    }

    private List<String> writeMerged(TrackerPayload body) {
        Map<String, List<ManualDto>> m = new LinkedHashMap<>();
        Map<String, List<AutomatedDto>> a = new LinkedHashMap<>();
        Map<String, List<MappingDto>> x = new LinkedHashMap<>();
        for (ManualDto d : body.manual()) m.computeIfAbsent(bucket(d.sourceWorkbook()), k -> new ArrayList<>()).add(d);
        for (AutomatedDto d : body.automated()) a.computeIfAbsent(bucket(d.sourceWorkbook()), k -> new ArrayList<>()).add(d);
        for (MappingDto d : body.mapping()) x.computeIfAbsent(bucket(d.sourceWorkbook()), k -> new ArrayList<>()).add(d);

        Set<String> all = new LinkedHashSet<>(workbookNames());
        all.addAll(m.keySet());
        all.addAll(a.keySet());
        all.addAll(x.keySet());
        List<String> written = new ArrayList<>();
        for (String name : all.stream().sorted().toList()) {
            replaceRows(name, new TrackerPayload(m.get(name), a.get(name), x.get(name)));
            written.add(name);
        }
        return written;
    }

    private static String bucket(String sourceWorkbook) {
        return WorkbookNames.normalize(
                sourceWorkbook == null || sourceWorkbook.isBlank() ? WorkbookNames.DEFAULT_WORKBOOK : sourceWorkbook);
    }

    private void replaceRows(String name, TrackerPayload t) {
        WorkbookEntity wb = workbooks.findByName(name).orElseGet(() -> {
            WorkbookEntity w = new WorkbookEntity();
            w.setName(name);
            return workbooks.save(w);
        });
        Long id = wb.getId();
        manualTc.deleteAllByWorkbookId(id);
        automated.deleteAllByWorkbookId(id);
        mapping.deleteAllByWorkbookId(id);

        List<ManualTcEntity> mRows = new ArrayList<>();
        for (ManualDto d : t.manual()) {
            ManualTcEntity e = new ManualTcEntity();
            e.setWorkbookId(id);
            e.setTcId(s(d.id()));
            e.setModule(s(d.module()));
            e.setStory(s(d.story()));
            e.setTitle(s(d.title()));
            e.setPreconditions(s(d.preconditions()));
            e.setSteps(s(d.steps()));
            e.setExpectedResult(s(d.expected()));
            e.setPriority(s(d.priority()));
            e.setType(d.type() == null || d.type().isBlank() ? "Functional" : d.type());
            e.setAutomationDecision(s(d.decision()));
            e.setOwner(s(d.owner()));
            e.setNotes(s(d.notes()));
            mRows.add(e);
        }
        manualTc.saveAll(mRows);

        List<AutomatedTestEntity> aRows = new ArrayList<>();
        for (AutomatedDto d : t.automated()) {
            AutomatedTestEntity e = new AutomatedTestEntity();
            e.setWorkbookId(id);
            e.setAutoId(s(d.id()));
            e.setName(s(d.name()));
            e.setFramework(s(d.framework()));
            e.setScriptPath(s(d.path()));
            e.setSuiteTag(s(d.tag()));
            e.setTestLevel(s(d.level()));
            e.setLastResult(s(d.lastResult()));
            e.setLastRunDate(s(d.lastRunDate()));
            e.setOwner(s(d.owner()));
            e.setNotes(s(d.notes()));
            aRows.add(e);
        }
        automated.saveAll(aRows);

        List<MappingRowEntity> xRows = new ArrayList<>();
        for (MappingDto d : t.mapping()) {
            MappingRowEntity e = new MappingRowEntity();
            e.setWorkbookId(id);
            e.setAutoId(s(d.autoId()));
            e.setTcId(s(d.tcId()));
            e.setChecks(s(d.checks()));
            xRows.add(e);
        }
        mapping.saveAll(xRows);
    }

    private static String s(String v) {
        return v == null ? "" : v;
    }

    private static Counts counts(TrackerPayload t) {
        return new Counts(t.manual().size(), t.automated().size(), t.mapping().size());
    }

    // --------------------------------------------------------------- delete

    @CacheEvict(cacheNames = "mergedTracker", allEntries = true)
    @Transactional
    public String deleteWorkbook(String name) {
        String n = WorkbookNames.normalize(name);
        WorkbookEntity wb = workbooks.findByName(n).orElseThrow(() -> new NoSuchElementException("Workbook not found: " + n));
        removeWorkbook(wb);
        return n;
    }

    @CacheEvict(cacheNames = "mergedTracker", allEntries = true)
    @Transactional
    public List<String> deleteAllWorkbooks() {
        List<String> removed = new ArrayList<>();
        for (WorkbookEntity wb : workbooks.findAll(Sort.by("name"))) {
            removed.add(wb.getName());
            removeWorkbook(wb);
        }
        return removed;
    }

    private void removeWorkbook(WorkbookEntity wb) {
        manualTc.deleteAllByWorkbookId(wb.getId());
        automated.deleteAllByWorkbookId(wb.getId());
        mapping.deleteAllByWorkbookId(wb.getId());
        workbooks.delete(wb);
        workbooks.flush();
    }

    // --------------------------------------------------------- import/export

    @CacheEvict(cacheNames = "mergedTracker", allEntries = true)
    @Transactional
    public ImportResult importUpload(String uploadName, byte[] data, boolean replace, String app) {
        String appCode = null;
        if (app != null && !app.isBlank()) appCode = requireApp(app);
        TrackerPayload parsed = xlsx.read(data);
        // Re-uploading a file with the same name always overwrites that workbook's rows (never appends or adds -2).
        String target = WorkbookNames.importTarget(uploadName, appCode);
        replaceRows(target, parsed);
        return new ImportResult(target, counts(parsed), appCode);
    }

    @Transactional(readOnly = true)
    public byte[] exportWorkbook(String name) {
        return xlsx.write(loadWorkbook(name));
    }

    @Transactional(readOnly = true)
    public byte[] exportApp(String app) {
        String code = requireApp(app);
        MergedTrackerResponse merged = buildMerged();
        List<ManualDto> manual = new ArrayList<>();
        Set<Key> manualKeys = new HashSet<>();
        for (ManualDto m : merged.manual()) {
            if (!Taxonomy.appForRow(m.module(), m.sourceWorkbook()).equals(code)) continue;
            manual.add(m);
            if (!m.id().isEmpty()) manualKeys.add(new Key(m.id(), m.sourceWorkbook()));
        }
        List<MappingDto> map = new ArrayList<>();
        Set<Key> autoKeys = new HashSet<>();
        for (MappingDto x : merged.mapping()) {
            if (!manualKeys.contains(new Key(x.tcId(), x.sourceWorkbook()))) continue;
            map.add(x);
            autoKeys.add(new Key(x.autoId(), x.sourceWorkbook()));
        }
        List<AutomatedDto> auto = merged.automated().stream()
                .filter(a -> autoKeys.contains(new Key(a.id(), a.sourceWorkbook())))
                .toList();
        return xlsx.write(new TrackerPayload(manual, auto, map));
    }

    public static String requireApp(String app) {
        String code = Taxonomy.normalizeApp(app);
        if (!Taxonomy.isKnownApp(code)) throw new IllegalArgumentException("Unknown app: " + app);
        return code;
    }

    // ---------------------------------------------------------- scoped delete

    private record ScopeResult(
            List<ManualDto> manual, List<AutomatedDto> automated, List<MappingDto> mapping, MergedTrackerResponse before) {

        ScopeCounts removed() {
            return new ScopeCounts(
                    before.manual().size() - manual.size(),
                    before.mapping().size() - mapping.size(),
                    before.automated().size() - automated.size());
        }
    }

    private ScopeResult applyScope(String code, String feature) {
        String featKey = feature == null || feature.isBlank() ? null : Taxonomy.flowKey(feature);
        MergedTrackerResponse merged = buildMerged();

        Set<Key> removedManual = new HashSet<>();
        List<ManualDto> manualOut = new ArrayList<>();
        for (ManualDto m : merged.manual()) {
            boolean inScope = Taxonomy.appForRow(m.module(), m.sourceWorkbook()).equals(code)
                    && (featKey == null
                            || Taxonomy.flowKey(Taxonomy.treeFeatureName(m.module(), m.sourceWorkbook()))
                                    .equals(featKey));
            if (inScope) {
                if (!m.id().isEmpty()) removedManual.add(new Key(m.id(), m.sourceWorkbook()));
            } else {
                manualOut.add(m);
            }
        }
        List<MappingDto> mappingOut = merged.mapping().stream()
                .filter(x -> !removedManual.contains(new Key(x.tcId(), x.sourceWorkbook())))
                .toList();
        Set<Key> remainingAuto = new HashSet<>();
        for (MappingDto x : mappingOut) remainingAuto.add(new Key(x.autoId(), x.sourceWorkbook()));
        Set<Key> hadMapping = new HashSet<>();
        for (MappingDto x : merged.mapping()) hadMapping.add(new Key(x.autoId(), x.sourceWorkbook()));
        List<AutomatedDto> autoOut = merged.automated().stream()
                .filter(a -> {
                    Key k = new Key(a.id(), a.sourceWorkbook());
                    return remainingAuto.contains(k) || !hadMapping.contains(k);
                })
                .toList();
        return new ScopeResult(manualOut, autoOut, mappingOut, merged);
    }

    @Transactional(readOnly = true)
    public ScopeCounts previewScope(String app, String feature) {
        return applyScope(requireApp(app), feature).removed();
    }

    @CacheEvict(cacheNames = "mergedTracker", allEntries = true)
    @Transactional
    public ScopeCounts deleteScope(String app, String feature) {
        ScopeResult r = applyScope(requireApp(app), feature);
        writeMerged(new TrackerPayload(r.manual(), r.automated(), r.mapping()));
        return r.removed();
    }

    // ------------------------------------------------------------- pagination

    /** Filter and paginate rows for {@code GET /api/tracker/rows}. */
    public PagedRowsResponse<?> paginateRows(
            TrackerPayload source,
            boolean singleWorkbook,
            String tab,
            String app,
            String flow,
            String q,
            String lens,
            int page,
            int size) {
        String safeTab = (tab == null || tab.isBlank()) ? "manual" : tab.trim().toLowerCase(Locale.ROOT);
        String appFilter = (app == null || app.isBlank() || app.equalsIgnoreCase("all")) ? null : app.trim().toLowerCase(Locale.ROOT);
        String flowFilter = (flow == null || flow.isBlank() || flow.equalsIgnoreCase("all")) ? null : Taxonomy.flowKey(flow);
        String query = (q == null) ? "" : q.trim().toLowerCase(Locale.ROOT);
        String statLens = (lens == null || lens.isBlank()) ? null : lens.trim().toLowerCase(Locale.ROOT);
        int safeSize = Math.max(1, Math.min(size, 500));

        Set<Key> mappedManualKeys = new HashSet<>();
        for (MappingDto x : source.mapping()) {
            mappedManualKeys.add(new Key(s(x.tcId()), s(x.sourceWorkbook())));
        }

        if ("automated".equals(safeTab)) {
            Map<Key, ManualDto> manualByKey = new HashMap<>();
            for (ManualDto m : source.manual()) manualByKey.putIfAbsent(new Key(s(m.id()), s(m.sourceWorkbook())), m);
            Map<Key, ManualDto> autoToManual = new HashMap<>();
            for (MappingDto x : source.mapping()) {
                Key ak = new Key(s(x.autoId()), s(x.sourceWorkbook()));
                if (autoToManual.containsKey(ak)) continue;
                ManualDto m = manualByKey.get(new Key(s(x.tcId()), s(x.sourceWorkbook())));
                if (m != null) autoToManual.put(ak, m);
            }
            List<AutomatedDto> filtered = new ArrayList<>();
            for (AutomatedDto a : source.automated()) {
                if (!singleWorkbook && (appFilter != null || flowFilter != null)) {
                    ManualDto linked = autoToManual.get(new Key(s(a.id()), s(a.sourceWorkbook())));
                    if (linked != null) {
                        if (!manualMatches(linked, appFilter, flowFilter)) continue;
                    } else if (flowFilter != null) {
                        continue;
                    } else if (!appFilter.equals(Taxonomy.workbookAppHint(a.sourceWorkbook()))) {
                        continue;
                    }
                }
                if (!query.isEmpty()) {
                    String hay = (s(a.id()) + " " + s(a.name()) + " " + s(a.path()) + " " + s(a.sourceWorkbook()))
                            .toLowerCase(Locale.ROOT);
                    if (!hay.contains(query)) continue;
                }
                if (statLens != null && !"automated".equals(statLens)) continue;
                filtered.add(a);
            }
            return slice(filtered, page, safeSize);
        }

        if ("mapping".equals(safeTab)) {
            Map<Key, ManualDto> manualByKey = new HashMap<>();
            for (ManualDto m : source.manual()) manualByKey.putIfAbsent(new Key(s(m.id()), s(m.sourceWorkbook())), m);
            List<MappingDto> filtered = new ArrayList<>();
            for (MappingDto x : source.mapping()) {
                if (!singleWorkbook && (appFilter != null || flowFilter != null)) {
                    ManualDto linked = manualByKey.get(new Key(s(x.tcId()), s(x.sourceWorkbook())));
                    if (linked != null) {
                        if (!manualMatches(linked, appFilter, flowFilter)) continue;
                    } else if (flowFilter != null) {
                        continue;
                    } else if (!appFilter.equals(Taxonomy.workbookAppHint(x.sourceWorkbook()))) {
                        continue;
                    }
                }
                if (!query.isEmpty()) {
                    String hay = (s(x.autoId()) + " " + s(x.tcId()) + " " + s(x.checks()) + " " + s(x.sourceWorkbook()))
                            .toLowerCase(Locale.ROOT);
                    if (!hay.contains(query)) continue;
                }
                if (statLens != null && !"mapping".equals(statLens)) continue;
                filtered.add(x);
            }
            return slice(filtered, page, safeSize);
        }

        // Default: manual
        List<ManualDto> filtered = new ArrayList<>();
        for (ManualDto m : source.manual()) {
            if (!singleWorkbook && !manualMatches(m, appFilter, flowFilter)) continue;
            if (!query.isEmpty()) {
                String hay = (s(m.id()) + " " + s(m.title()) + " " + s(m.module()) + " "
                                + s(m.sourceWorkbook()) + " " + s(m.decision()))
                        .toLowerCase(Locale.ROOT);
                if (!hay.contains(query)) continue;
            }
            if (statLens != null) {
                switch (statLens) {
                    case "manual" -> {}
                    case "feasible", "not_feasible", "undecided" -> {
                        if (!statLens.equals(Taxonomy.automationFeasibility(m.decision()))) continue;
                    }
                    case "yet_to_automate" -> {
                        boolean yet = "feasible".equals(Taxonomy.automationFeasibility(m.decision()))
                                && !Taxonomy.isAlreadyAutomatedDecision(m.decision())
                                && !mappedManualKeys.contains(new Key(s(m.id()), s(m.sourceWorkbook())));
                        if (!yet) continue;
                    }
                    default -> {
                        continue;
                    }
                }
            }
            filtered.add(m);
        }
        return slice(filtered, page, safeSize);
    }

    private static boolean manualMatches(ManualDto m, String appFilter, String flowFilter) {
        if (appFilter != null && !appFilter.equals(Taxonomy.appForRow(m.module(), m.sourceWorkbook()))) return false;
        if (flowFilter != null && !flowFilter.equals(Taxonomy.flowKey(Taxonomy.treeFeatureName(m.module(), m.sourceWorkbook())))) {
            return false;
        }
        return true;
    }

    private static <T> PagedRowsResponse<T> slice(List<T> all, int requestedPage, int size) {
        int total = all.size();
        int totalPages = total == 0 ? 1 : (int) Math.ceil((double) total / size);
        int page = Math.max(1, Math.min(requestedPage, totalPages));
        int from = (page - 1) * size;
        int to = Math.min(from + size, total);
        List<T> items = from >= total ? List.of() : all.subList(from, to);
        return new PagedRowsResponse<>(items, page, size, total, totalPages, page < totalPages, page > 1);
    }
}
