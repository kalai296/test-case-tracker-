package com.swiggy.testcasetracker.service;

import java.util.Locale;
import java.util.function.Predicate;

public final class WorkbookNames {

    private WorkbookNames() {}

    public static final String DEFAULT_WORKBOOK = "food-nux-login.xlsx";

    /** Basename only, safe characters, always ends with {@code .xlsx}. */
    public static String normalize(String name) {
        String base = name == null ? "" : name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).trim();
        if (base.isEmpty()) throw new IllegalArgumentException("Workbook name is required");
        if (base.toLowerCase(Locale.ROOT).endsWith(".xlsx")) base = base.substring(0, base.length() - 5);
        if (base.contains("..")) throw new IllegalArgumentException("Invalid workbook name");
        String cleaned = base.replaceAll("[^A-Za-z0-9._-]+", "-").replaceAll("^-+|-+$", "");
        if (cleaned.isEmpty()) throw new IllegalArgumentException("Invalid workbook name");
        return cleaned + ".xlsx";
    }

    /** Avoid clobbering existing workbooks: {@code name.xlsx} → {@code name-2.xlsx}, … */
    public static String dedupe(String normalized, Predicate<String> exists) {
        if (!exists.test(normalized)) return normalized;
        String stem = normalized.substring(0, normalized.length() - 5);
        int n = 2;
        while (exists.test(stem + "-" + n + ".xlsx")) n++;
        return stem + "-" + n + ".xlsx";
    }

    /** Upload name, optionally prefixed with the app code ({@code toing-…}). */
    public static String importTarget(String uploadName, String appCode) {
        String base = normalize(uploadName == null || uploadName.isBlank() ? "imported-tracker.xlsx" : uploadName);
        if (appCode != null) {
            String stem = base.substring(0, base.length() - 5);
            String lower = stem.toLowerCase(Locale.ROOT);
            if (!lower.startsWith(appCode + "-") && !java.util.Arrays.asList(lower.split("-")).contains(appCode)) {
                base = normalize(appCode + "-" + stem + ".xlsx");
            }
        }
        return base;
    }
}
