package com.swiggy.testcasetracker.service;

import com.swiggy.testcasetracker.web.MergedTrackerResponse.AutomatedDto;
import com.swiggy.testcasetracker.web.MergedTrackerResponse.ManualDto;
import com.swiggy.testcasetracker.web.MergedTrackerResponse.MappingDto;
import com.swiggy.testcasetracker.web.TrackerPayload;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

/** Reads and writes the Manual TCs / Automated Tests / Mapping workbook layout. */
@Component
public class XlsxIo {

    static final List<String> MANUAL_HEADERS = List.of(
            "TC ID", "Module", "Requirement / Story ID", "Title", "Preconditions", "Steps",
            "Expected Result", "Priority", "Type", "Automation Decision", "Owner", "Notes");
    static final List<String> AUTOMATED_HEADERS = List.of(
            "Auto ID", "Test Name", "Framework", "Script / Feature Path", "Suite / Tag", "Test Level",
            "Last Run Result", "Last Run Date", "Owner", "Notes");
    static final List<String> MAPPING_HEADERS =
            List.of("Auto ID", "Manual TC ID", "What the automated test checks for this case");

    static final String SHEET_MANUAL = "Manual TCs";
    static final String SHEET_AUTOMATED = "Automated Tests";
    static final String SHEET_MAPPING = "Mapping";

    private static final Map<String, List<String>> TAB_CANDIDATES = Map.of(
            SHEET_MANUAL,
            List.of("manual tcs", "manual tc", "manual", "manual test cases", "test cases", "login", "login logout"),
            SHEET_AUTOMATED,
            List.of("automated tests", "automated test", "automated", "automation"),
            SHEET_MAPPING,
            List.of("mapping", "map", "links"));

    // ---------------------------------------------------------------- read

    public TrackerPayload read(byte[] data) {
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(data))) {
            DataFormatter fmt = new DataFormatter();
            FormulaEvaluator eval = wb.getCreationHelper().createFormulaEvaluator();

            List<String> names = new ArrayList<>();
            for (int i = 0; i < wb.getNumberOfSheets(); i++) names.add(wb.getSheetName(i));

            Sheet manualWs = resolveSheet(wb, SHEET_MANUAL);
            if (manualWs == null) manualWs = findSheetByHeaders(wb, fmt, eval, "tc id", "title");
            if (manualWs == null && names.size() == 1) {
                Sheet only = wb.getSheetAt(0);
                if (headerKeys(only, fmt, eval).contains("tc id")) manualWs = only;
            }
            Sheet autoWs = resolveSheet(wb, SHEET_AUTOMATED);
            if (autoWs == null) autoWs = findSheetByHeaders(wb, fmt, eval, "auto id", "test name");
            Sheet mapWs = resolveSheet(wb, SHEET_MAPPING);
            if (mapWs == null) mapWs = findSheetByHeaders(wb, fmt, eval, "auto id", "manual tc id");

            if (manualWs == null) {
                throw new IllegalArgumentException(
                        "Could not find a Manual TCs worksheet. Expected a tab named «" + SHEET_MANUAL
                                + "» (or headers «TC ID» + «Title»). Tabs in this file: "
                                + (names.isEmpty() ? "(none)" : String.join(", ", names))
                                + ". If you used Google Sheets «Download», export the whole workbook (not «Current sheet only»).");
            }

            List<ManualDto> manual = new ArrayList<>();
            for (Map<String, String> r : records(manualWs, MANUAL_HEADERS.size(), fmt, eval)) {
                String id = pick(r, "TC ID");
                if (id.isEmpty()) continue;
                String type = pick(r, "Type");
                manual.add(new ManualDto(
                        id, pick(r, "Module"), pick(r, "Requirement / Story ID"), pick(r, "Title"),
                        pick(r, "Preconditions"), pick(r, "Steps"), pick(r, "Expected Result"),
                        pick(r, "Priority"), type.isEmpty() ? "Functional" : type,
                        pick(r, "Automation Decision"), pick(r, "Owner"), pick(r, "Notes"), null));
            }
            if (manual.isEmpty()) {
                throw new IllegalArgumentException(
                        "Found the manual tab but no rows with a «TC ID». Check that row 1 is the header row.");
            }

            List<AutomatedDto> automated = new ArrayList<>();
            if (autoWs != null) {
                for (Map<String, String> r : records(autoWs, AUTOMATED_HEADERS.size(), fmt, eval)) {
                    String id = pick(r, "Auto ID");
                    if (id.isEmpty()) continue;
                    automated.add(new AutomatedDto(
                            id, pick(r, "Test Name"), pick(r, "Framework"), pick(r, "Script / Feature Path"),
                            pick(r, "Suite / Tag"), pick(r, "Test Level"), pick(r, "Last Run Result"),
                            pick(r, "Last Run Date"), pick(r, "Owner"), pick(r, "Notes"), null));
                }
            }

            List<MappingDto> mapping = new ArrayList<>();
            if (mapWs != null) {
                for (Map<String, String> r : records(mapWs, MAPPING_HEADERS.size(), fmt, eval)) {
                    String autoId = pick(r, "Auto ID");
                    String tcId = pick(r, "Manual TC ID");
                    if (autoId.isEmpty() || tcId.isEmpty()) continue;
                    mapping.add(new MappingDto(
                            autoId, tcId, pick(r, "What the automated test checks for this case"), null));
                }
            }
            return new TrackerPayload(manual, automated, mapping);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Could not open Excel file: " + e.getMessage(), e);
        }
    }

    private static String norm(String s) {
        return (s == null ? "" : s).toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    private static Sheet resolveSheet(Workbook wb, String canonical) {
        Sheet exact = wb.getSheet(canonical);
        if (exact != null) return exact;
        String want = norm(canonical);
        for (int i = 0; i < wb.getNumberOfSheets(); i++) {
            if (norm(wb.getSheetName(i)).equals(want)) return wb.getSheetAt(i);
        }
        for (String alias : TAB_CANDIDATES.getOrDefault(canonical, List.of())) {
            for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                String n = norm(wb.getSheetName(i));
                if (n.equals(alias) || n.contains(alias)) return wb.getSheetAt(i);
            }
        }
        return null;
    }

    private static Set<String> headerKeys(Sheet ws, DataFormatter fmt, FormulaEvaluator eval) {
        Set<String> keys = new HashSet<>();
        for (int r = 0; r < 5; r++) {
            Row row = ws.getRow(r);
            if (row == null) continue;
            for (int c = 0; c < 30; c++) {
                Cell cell = row.getCell(c);
                if (cell == null) continue;
                String k = fmt.formatCellValue(cell, eval).trim().toLowerCase(Locale.ROOT);
                if (!k.isEmpty()) keys.add(k);
            }
        }
        return keys;
    }

    private static Sheet findSheetByHeaders(Workbook wb, DataFormatter fmt, FormulaEvaluator eval, String... need) {
        for (int i = 0; i < wb.getNumberOfSheets(); i++) {
            Set<String> keys = headerKeys(wb.getSheetAt(i), fmt, eval);
            if (keys.containsAll(List.of(need))) return wb.getSheetAt(i);
        }
        return null;
    }

    private static List<Map<String, String>> records(Sheet ws, int width, DataFormatter fmt, FormulaEvaluator eval) {
        List<Map<String, String>> out = new ArrayList<>();
        Row head = ws.getRow(ws.getFirstRowNum());
        if (head == null) return out;
        String[] heads = new String[width];
        for (int c = 0; c < width; c++) {
            Cell cell = head.getCell(c);
            heads[c] = cell == null ? "" : fmt.formatCellValue(cell, eval).trim();
        }
        for (int r = ws.getFirstRowNum() + 1; r <= ws.getLastRowNum(); r++) {
            Row row = ws.getRow(r);
            if (row == null) continue;
            Map<String, String> rec = new LinkedHashMap<>();
            boolean any = false;
            for (int c = 0; c < width; c++) {
                Cell cell = row.getCell(c);
                String v = cell == null ? "" : fmt.formatCellValue(cell, eval).trim();
                if (!v.isEmpty()) any = true;
                if (!heads[c].isEmpty()) rec.put(heads[c], v);
            }
            if (any) out.add(rec);
        }
        return out;
    }

    private static String pick(Map<String, String> rec, String name) {
        for (Map.Entry<String, String> e : rec.entrySet()) {
            if (e.getKey().equalsIgnoreCase(name)) {
                String v = e.getValue();
                return v == null ? "" : v.trim();
            }
        }
        return "";
    }

    // --------------------------------------------------------------- write

    public byte[] write(TrackerPayload t) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet m = wb.createSheet(SHEET_MANUAL);
            header(m, MANUAL_HEADERS);
            int i = 1;
            for (ManualDto d : t.manual()) {
                row(m, i++, d.id(), d.module(), d.story(), d.title(), d.preconditions(), d.steps(), d.expected(),
                        d.priority(), d.type(), d.decision(), d.owner(), d.notes());
            }
            Sheet a = wb.createSheet(SHEET_AUTOMATED);
            header(a, AUTOMATED_HEADERS);
            i = 1;
            for (AutomatedDto d : t.automated()) {
                row(a, i++, d.id(), d.name(), d.framework(), d.path(), d.tag(), d.level(), d.lastResult(),
                        d.lastRunDate(), d.owner(), d.notes());
            }
            Sheet x = wb.createSheet(SHEET_MAPPING);
            header(x, MAPPING_HEADERS);
            i = 1;
            for (MappingDto d : t.mapping()) row(x, i++, d.autoId(), d.tcId(), d.checks());
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Could not write xlsx", e);
        }
    }

    private static void header(Sheet s, List<String> heads) {
        Row r = s.createRow(0);
        for (int c = 0; c < heads.size(); c++) r.createCell(c).setCellValue(heads.get(c));
    }

    private static void row(Sheet s, int idx, String... values) {
        Row r = s.createRow(idx);
        for (int c = 0; c < values.length; c++) r.createCell(c).setCellValue(values[c] == null ? "" : values[c]);
    }
}
