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
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

/**
 * Reads and writes the Manual TCs / Automated Tests / Mapping workbook layout.
 * Supports both single-section workbooks (Manual TCs / Automated Tests / Mapping)
 * and multi-section workbooks (e.g. NUX Manual TCs, Menu Manual TCs, Track Manual TCs, …),
 * ignoring hidden legacy sheets when visible data sheets exist.
 */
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

    // ---------------------------------------------------------------- read

    public TrackerPayload read(byte[] data) {
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(data))) {
            DataFormatter fmt = new DataFormatter();

            List<String> names = new ArrayList<>();
            List<Sheet> visible = new ArrayList<>();
            List<Sheet> all = new ArrayList<>();
            for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                Sheet s = wb.getSheetAt(i);
                names.add(s.getSheetName());
                all.add(s);
                if (!wb.isSheetHidden(i) && !wb.isSheetVeryHidden(i)) {
                    visible.add(s);
                }
            }

            // Prefer visible sheets so hidden legacy/backup tabs aren't imported or duplicated.
            Classified sheets = classify(visible, fmt);
            if (sheets.manual().isEmpty()) {
                sheets = classify(all, fmt);
            }

            if (sheets.manual().isEmpty()) {
                throw new IllegalArgumentException(
                        "Could not find a Manual TCs worksheet. Expected a tab named «" + SHEET_MANUAL
                                + "» (or headers «TC ID» + «Title»). Tabs in this file: "
                                + (names.isEmpty() ? "(none)" : String.join(", ", names))
                                + ". If you used Google Sheets «Download», export the whole workbook (not «Current sheet only»).");
            }

            List<ManualDto> manual = new ArrayList<>();
            for (Sheet ws : sheets.manual()) {
                for (Map<String, String> r : records(ws, fmt)) {
                    String id = pick(r, "TC ID");
                    if (id.isEmpty()) continue;
                    String type = pick(r, "Type");
                    manual.add(new ManualDto(
                            id, pick(r, "Module"), pick(r, "Requirement / Story ID"), pick(r, "Title"),
                            pick(r, "Preconditions"), pick(r, "Steps"), pick(r, "Expected Result"),
                            pick(r, "Priority"), type.isEmpty() ? "Functional" : type,
                            pick(r, "Automation Decision"), pick(r, "Owner"), pick(r, "Notes"), null));
                }
            }
            if (manual.isEmpty()) {
                throw new IllegalArgumentException(
                        "Found the manual tab but no rows with a «TC ID». Check that row 1 is the header row.");
            }

            List<AutomatedDto> automated = new ArrayList<>();
            for (Sheet ws : sheets.automated()) {
                for (Map<String, String> r : records(ws, fmt)) {
                    String id = pick(r, "Auto ID");
                    if (id.isEmpty()) continue;
                    automated.add(new AutomatedDto(
                            id, pick(r, "Test Name"), pick(r, "Framework"), pick(r, "Script / Feature Path"),
                            pick(r, "Suite / Tag"), pick(r, "Test Level"), pick(r, "Last Run Result"),
                            pick(r, "Last Run Date"), pick(r, "Owner"), pick(r, "Notes"), null));
                }
            }

            List<MappingDto> mapping = new ArrayList<>();
            for (Sheet ws : sheets.mapping()) {
                for (Map<String, String> r : records(ws, fmt)) {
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

    private record Classified(List<Sheet> manual, List<Sheet> automated, List<Sheet> mapping) {}

    private static Classified classify(List<Sheet> candidates, DataFormatter fmt) {
        List<Sheet> manual = new ArrayList<>();
        List<Sheet> automated = new ArrayList<>();
        List<Sheet> mapping = new ArrayList<>();

        for (Sheet ws : candidates) {
            Set<String> keys = headerKeys(ws, fmt);
            if (keys.contains("auto id") && keys.contains("manual tc id")) {
                mapping.add(ws);
            } else if (keys.contains("auto id") && keys.contains("test name")) {
                automated.add(ws);
            } else if (keys.contains("tc id") && keys.contains("title")) {
                manual.add(ws);
            } else if (candidates.size() == 1 && keys.contains("tc id")) {
                manual.add(ws);
            }
        }
        return new Classified(manual, automated, mapping);
    }

    private static Set<String> headerKeys(Sheet ws, DataFormatter fmt) {
        Set<String> keys = new HashSet<>();
        int first = ws.getFirstRowNum();
        int last = Math.min(ws.getLastRowNum(), first + 4);
        for (int r = first; r <= last; r++) {
            Row row = ws.getRow(r);
            if (row == null) continue;
            int maxCol = Math.min(row.getLastCellNum(), 30);
            for (int c = 0; c < maxCol; c++) {
                String k = cellText(row.getCell(c), fmt).toLowerCase(Locale.ROOT);
                if (!k.isEmpty()) keys.add(k);
            }
        }
        return keys;
    }

    /** Read cached value without re-evaluating formulas (fast and avoids unsupported-function errors). */
    private static String cellText(Cell cell, DataFormatter fmt) {
        if (cell == null) return "";
        if (cell.getCellType() == CellType.FORMULA) {
            return switch (cell.getCachedFormulaResultType()) {
                case STRING -> cell.getStringCellValue().trim();
                case NUMERIC -> fmt.formatRawCellContents(
                                cell.getNumericCellValue(),
                                cell.getCellStyle().getDataFormat(),
                                cell.getCellStyle().getDataFormatString())
                        .trim();
                case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
                default -> "";
            };
        }
        return fmt.formatCellValue(cell).trim();
    }

    private static List<Map<String, String>> records(Sheet ws, DataFormatter fmt) {
        List<Map<String, String>> out = new ArrayList<>();
        Row head = ws.getRow(ws.getFirstRowNum());
        if (head == null) return out;
        int width = Math.max(0, head.getLastCellNum());
        if (width == 0) return out;
        String[] heads = new String[width];
        for (int c = 0; c < width; c++) {
            heads[c] = cellText(head.getCell(c), fmt);
        }
        for (int r = ws.getFirstRowNum() + 1; r <= ws.getLastRowNum(); r++) {
            Row row = ws.getRow(r);
            if (row == null) continue;
            Map<String, String> rec = new LinkedHashMap<>();
            boolean any = false;
            for (int c = 0; c < width; c++) {
                if (heads[c].isEmpty()) continue;
                String v = cellText(row.getCell(c), fmt);
                if (!v.isEmpty()) any = true;
                rec.put(heads[c], v);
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
