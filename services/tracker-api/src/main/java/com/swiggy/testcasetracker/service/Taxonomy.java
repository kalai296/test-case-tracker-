package com.swiggy.testcasetracker.service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * App + feature taxonomy for the Module column and workbook file names.
 * Kept in sync with {@code frontend/src/lib/taxonomy.ts} so the coverage tree and scoped delete/export agree.
 */
public final class Taxonomy {

    private Taxonomy() {}

    public static final List<String> APP_CODES = List.of("food", "do", "im", "portal", "toing", "cg");

    public static final Map<String, String> APP_LABEL = Map.of(
            "food", "Food",
            "do", "DO",
            "im", "IM",
            "portal", "Portal",
            "toing", "Toing",
            "cg", "CG");

    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("food", "food"),
            Map.entry("food-bl", "food"),
            Map.entry("food bl", "food"),
            Map.entry("swiggy super", "food"),
            Map.entry("super", "food"),
            Map.entry("swiggy food", "food"),
            Map.entry("dineout", "do"),
            Map.entry("do", "do"),
            Map.entry("dine out", "do"),
            Map.entry("instamart", "im"),
            Map.entry("im", "im"),
            Map.entry("instamart shell", "im"),
            Map.entry("portal", "portal"),
            Map.entry("web", "portal"),
            Map.entry("mweb", "portal"),
            Map.entry("dweb", "portal"),
            Map.entry("toing", "toing"),
            Map.entry("cg", "cg"),
            Map.entry("cbcc", "cg"));

    private static final Set<String> SUB_TOKENS = Set.of("screen", "screens", "feature", "features");

    private static final Set<String> SKIP_SEGMENTS = Set.of(
            "tracker", "test", "case", "cases", "testcase", "testcases", "food", "toing", "nux", "sheet",
            "do", "im", "portal", "cg", "cbcc", "the", "and", "swiggy");

    private static final Set<String> APP_LABEL_NAMES =
            Set.of("food", "do", "im", "portal", "toing", "cg", "swiggy super", "super");

    private static final Pattern TRACKER_TITLE =
            Pattern.compile("(?:test\\s*cases?|testcases?)\\s*tracker\\s*[-–—]\\s*(.+)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern TRACKER_SUFFIX =
            Pattern.compile("\\btracker\\b\\s*[-–—]\\s*(.+)$", Pattern.CASE_INSENSITIVE);

    public record ModuleParts(String app, String name, String area) {}

    public static String normalizeApp(String raw) {
        String key = (raw == null ? "" : raw).trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (key.isEmpty()) return "food";
        return ALIASES.getOrDefault(key, key);
    }

    public static boolean isKnownApp(String code) {
        return APP_CODES.contains(code);
    }

    public static ModuleParts parseModule(String module) {
        List<String> parts = Arrays.stream((module == null ? "" : module).split("\\|"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        if (parts.isEmpty()) return new ModuleParts("food", "", "");
        String app = normalizeApp(parts.get(0));
        String second = parts.size() > 1 ? parts.get(1).toLowerCase(Locale.ROOT) : "";
        if (SUB_TOKENS.contains(second)) {
            return new ModuleParts(
                    app, parts.size() > 2 ? parts.get(2) : "", parts.size() > 3 ? join(parts, 3) : "");
        }
        return new ModuleParts(app, parts.size() > 1 ? parts.get(1) : "", parts.size() > 2 ? join(parts, 2) : "");
    }

    private static String join(List<String> parts, int from) {
        return String.join(" | ", parts.subList(from, parts.size()));
    }

    private static String humanizeFeatureTail(String tail) {
        String text = (tail == null ? "" : tail).replaceAll("(?i)\\.xlsx$", "").trim();
        text = text.replaceAll("[-_]+", " ").replaceAll("\\s+", " ").trim();
        if (text.isEmpty() || text.chars().allMatch(Character::isDigit)) return "";
        return Arrays.stream(text.split(" "))
                .map(p -> p.isEmpty() ? p : p.substring(0, 1).toUpperCase(Locale.ROOT) + p.substring(1))
                .collect(Collectors.joining(" "));
    }

    private static String workbookStemForFeature(String workbook) {
        String stem = workbook.replaceAll("(?i)\\.xlsx$", "").trim();
        for (String code : APP_CODES) {
            String prefix = code + "-";
            if (stem.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                stem = stem.substring(prefix.length()).replaceAll("^[-_]+", "");
                break;
            }
        }
        return stem.replaceAll("(?i)-\\d+$", "");
    }

    private static boolean looksLikeTrackerWorkbook(String workbook) {
        String w = workbook.toLowerCase(Locale.ROOT);
        return w.contains("tracker") || w.contains("testcase") || w.contains("test-case");
    }

    /** Derive one tree feature from the upload filename (e.g. {@code portal-Tracker---Cart-Revamp.xlsx}). */
    public static String workbookFeatureHint(String workbook) {
        if (workbook == null || workbook.isBlank()) return null;
        String stem = workbookStemForFeature(workbook);
        if (stem.contains("---")) {
            String tail = humanizeFeatureTail(stem.substring(stem.lastIndexOf("---") + 3));
            if (!tail.isEmpty()) return tail;
        }
        for (Pattern p : List.of(TRACKER_TITLE, TRACKER_SUFFIX)) {
            Matcher m = p.matcher(stem);
            if (m.find()) {
                String tail = humanizeFeatureTail(m.group(1));
                if (!tail.isEmpty()) return tail;
            }
        }
        String lowered = stem.toLowerCase(Locale.ROOT);
        if (!lowered.contains("tracker") && !lowered.contains("login") && !lowered.contains("logout")) {
            return null;
        }
        List<String> segs = Arrays.stream(lowered.split("[-_]+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty() && !SKIP_SEGMENTS.contains(s))
                .toList();
        if (segs.isEmpty()) return null;
        String word = segs.get(segs.size() - 1);
        if (word.chars().allMatch(Character::isDigit) || APP_LABEL_NAMES.contains(word)) return null;
        return word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1);
    }

    /** Map an upload filename to an app code (filename wins over the Module column). */
    public static String workbookAppHint(String workbook) {
        if (workbook == null || workbook.isBlank()) return null;
        String w = workbook.toLowerCase(Locale.ROOT);
        if (w.contains("toing")) return "toing";
        if (w.contains("cbcc") || Pattern.compile("(?<![a-z])cg(?![a-z])").matcher(w).find()) return "cg";
        if (w.contains("dineout")
                || w.contains("dine-out")
                || Pattern.compile("(?<![a-z])do(?![a-z])").matcher(w).find()) return "do";
        if (w.contains("instamart") || Pattern.compile("(?<![a-z])im(?![a-z])").matcher(w).find()) return "im";
        if (w.contains("portal") || Pattern.compile("(?<![a-z])web(?![a-z])").matcher(w).find()) return "portal";
        if (w.contains("food") || w.contains("swiggy")) return "food";
        return null;
    }

    public static String appForRow(String module, String sourceWorkbook) {
        String hint = workbookAppHint(sourceWorkbook);
        return hint != null ? hint : parseModule(module).app();
    }

    /** Coverage-tree feature label: workbook upload name wins over Module sub-segments. */
    public static String treeFeatureName(String module, String sourceWorkbook) {
        String hint = workbookFeatureHint(sourceWorkbook);
        if (hint != null) return hint;
        String name = parseModule(module).name().trim();
        if (!name.isEmpty()
                && sourceWorkbook != null
                && APP_LABEL_NAMES.contains(name.toLowerCase(Locale.ROOT))
                && looksLikeTrackerWorkbook(sourceWorkbook)) {
            return "Unassigned";
        }
        return name.isEmpty() ? "Unassigned" : name;
    }

    public static String flowKey(String name) {
        String s = name == null ? "" : name.trim();
        return s.isEmpty() ? "__unassigned__" : s.toLowerCase(Locale.ROOT);
    }

    private static final List<String> NOT_FEASIBLE_PHRASES = List.of(
            "not feasible", "not automatable", "non automatable", "non-automatable", "nonautomatable",
            "infeasible", "manual only", "cannot automate", "can't automate", "no automation");

    private static final List<String> FEASIBLE_PHRASES = List.of(
            "already automated", "automated", "automate", "candidate", "automatable", "feasible", "yes",
            "in progress", "wip", "partial automation");

    private static final List<String> UNDECIDED_PHRASES =
            List.of("pending", "review", "tbd", "unknown", "to be decided");

    /** Mirrors {@code frontend/src/lib/taxonomy.ts#automationFeasibility}. */
    public static String automationFeasibility(String decision) {
        String raw = decision == null ? "" : decision.trim();
        if (raw.isEmpty()) return "undecided";
        String low = raw.toLowerCase(Locale.ROOT);
        if (low.equals("no") || low.equals("n")) return "not_feasible";
        for (String p : NOT_FEASIBLE_PHRASES) if (low.contains(p)) return "not_feasible";
        for (String p : FEASIBLE_PHRASES) if (low.contains(p)) return "feasible";
        if (low.contains("automate") && !low.contains("not")) return "feasible";
        for (String p : UNDECIDED_PHRASES) if (low.contains(p)) return "undecided";
        return "undecided";
    }

    public static boolean isAlreadyAutomatedDecision(String decision) {
        return decision != null && decision.trim().toLowerCase(Locale.ROOT).contains("already automated");
    }
}
