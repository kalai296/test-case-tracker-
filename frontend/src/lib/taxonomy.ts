// App + feature taxonomy for the Module column and workbook file names.
// Keep in sync with services/tracker-api/.../service/Taxonomy.java (scoped delete/export use the same rules).

import type { Manual } from "./types";

export const APP_LABELS: Record<string, string> = {
  food: "Food",
  do: "DO",
  im: "IM",
  portal: "Portal",
  toing: "Toing",
  cg: "CG",
};

const APP_ALIASES: Record<string, string> = {
  food: "food",
  "food-bl": "food",
  "food bl": "food",
  "swiggy super": "food",
  super: "food",
  "swiggy food": "food",
  dineout: "do",
  do: "do",
  "dine out": "do",
  instamart: "im",
  im: "im",
  "instamart shell": "im",
  portal: "portal",
  web: "portal",
  mweb: "portal",
  dweb: "portal",
  toing: "toing",
  cg: "cg",
  cbcc: "cg",
};

const WB_FEATURE_SKIP = new Set([
  "tracker", "test", "case", "cases", "testcase", "testcases", "food", "toing", "nux", "sheet",
  "do", "im", "portal", "cg", "cbcc", "the", "and", "swiggy",
]);

const APP_LABEL_NAMES = new Set(["food", "do", "im", "portal", "toing", "cg", "swiggy super", "super"]);

export function flowKey(name: string | undefined): string {
  const s = (name || "").trim();
  return s ? s.toLowerCase() : "__unassigned__";
}

export function flowLabel(name: string | undefined): string {
  const s = (name || "").trim();
  return s || "Unassigned";
}

export function normalizeApp(raw: string): string {
  const key = (raw || "").trim().toLowerCase().replace(/\s+/g, " ");
  return APP_ALIASES[key] || key || "food";
}

export function parseModule(module: string): { app: string; name: string; area: string } {
  const parts = (module || "")
    .split("|")
    .map((s) => s.trim())
    .filter(Boolean);
  if (!parts.length) return { app: "food", name: "", area: "" };
  const app = normalizeApp(parts[0]);
  const second = (parts[1] || "").toLowerCase();
  if (["screen", "screens", "feature", "features"].includes(second)) {
    return { app, name: parts[2] || "", area: parts.slice(3).join(" | ") };
  }
  return { app, name: parts[1] || "", area: parts.slice(2).join(" | ") };
}

function humanizeFeatureTail(tail: string): string {
  let text = String(tail || "").replace(/\.xlsx$/i, "").trim();
  text = text.replace(/[-_]+/g, " ").replace(/\s+/g, " ").trim();
  if (!text || /^\d+$/.test(text)) return "";
  return text
    .split(" ")
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(" ");
}

function workbookStemForFeature(workbook: string): string {
  let stem = String(workbook || "").replace(/\.xlsx$/i, "").trim();
  for (const code of Object.keys(APP_LABELS)) {
    const prefix = `${code}-`;
    if (stem.toLowerCase().startsWith(prefix)) {
      stem = stem.slice(prefix.length).replace(/^[-_]+/, "");
      break;
    }
  }
  return stem.replace(/-\d+$/i, "");
}

function looksLikeTrackerWorkbook(workbook: string): boolean {
  const w = String(workbook || "").toLowerCase();
  return w.includes("tracker") || w.includes("testcase") || w.includes("test-case");
}

/** One feature per upload file, e.g. portal-Testcase-Tracker---Cart-Revamp.xlsx → "Cart Revamp". */
export function workbookFeatureHint(workbook?: string): string | null {
  if (!workbook) return null;
  const stem = workbookStemForFeature(workbook);
  if (stem.includes("---")) {
    const tail = humanizeFeatureTail(stem.split("---").pop() || "");
    if (tail) return tail;
  }
  const titleAfterTracker = stem.match(/(?:test\s*cases?|testcases?)\s*tracker\s*[-–—]\s*(.+)$/i);
  if (titleAfterTracker) {
    const tail = humanizeFeatureTail(titleAfterTracker[1]);
    if (tail) return tail;
  }
  const suffixAfterTracker = stem.match(/\btracker\b\s*[-–—]\s*(.+)$/i);
  if (suffixAfterTracker) {
    const tail = humanizeFeatureTail(suffixAfterTracker[1]);
    if (tail) return tail;
  }
  const lowered = stem.toLowerCase();
  if (!lowered.includes("tracker") && !lowered.includes("login") && !lowered.includes("logout")) return null;
  const segs = lowered
    .split(/[-_]+/)
    .map((s) => s.trim())
    .filter((s) => s && !WB_FEATURE_SKIP.has(s));
  if (!segs.length) return null;
  const word = segs[segs.length - 1];
  if (/^\d+$/.test(word) || APP_LABEL_NAMES.has(word)) return null;
  return word.charAt(0).toUpperCase() + word.slice(1);
}

/** Upload filename → app code (filename wins over the Module column). */
export function workbookAppHint(name?: string): string | null {
  if (!name) return null;
  const w = String(name).toLowerCase();
  if (w.includes("toing")) return "toing";
  if (w.includes("cbcc") || /(?<![a-z])cg(?![a-z])/.test(w)) return "cg";
  if (w.includes("dineout") || w.includes("dine-out") || /(?<![a-z])do(?![a-z])/.test(w)) return "do";
  if (w.includes("instamart") || /(?<![a-z])im(?![a-z])/.test(w)) return "im";
  if (w.includes("portal") || /(?<![a-z])web(?![a-z])/.test(w)) return "portal";
  if (w.includes("food") || w.includes("swiggy")) return "food";
  return null;
}

export function appForManualRow(row: Manual): string {
  return workbookAppHint(row.sourceWorkbook) || parseModule(row.module || "").app;
}

/** One coverage-tree feature per upload file; ignores Module sub-labels like Logout / Webcart. */
export function treeFeatureLabel(row: Manual): string {
  const hint = workbookFeatureHint(row.sourceWorkbook);
  if (hint) return hint;
  const name = (parseModule(row.module || "").name || "").trim();
  if (
    name &&
    row.sourceWorkbook &&
    APP_LABEL_NAMES.has(name.toLowerCase()) &&
    looksLikeTrackerWorkbook(row.sourceWorkbook)
  ) {
    return "Unassigned";
  }
  return flowLabel(name);
}

// ---------------------------------------------------------------- automation decision buckets

export type Feasibility = "feasible" | "not_feasible" | "undecided";

const NOT_FEASIBLE = [
  "not feasible", "not automatable", "non automatable", "non-automatable", "nonautomatable",
  "infeasible", "manual only", "cannot automate", "can't automate", "no automation",
];
const FEASIBLE = [
  "already automated", "automated", "automate", "candidate", "automatable", "feasible", "yes",
  "in progress", "wip", "partial automation",
];
const UNDECIDED = ["pending", "review", "tbd", "unknown", "to be decided"];

export function automationFeasibility(decision: string | undefined): Feasibility {
  const raw = (decision || "").trim();
  if (!raw) return "undecided";
  const low = raw.toLowerCase();
  if (low === "no" || low === "n") return "not_feasible";
  if (NOT_FEASIBLE.some((p) => low.includes(p))) return "not_feasible";
  if (FEASIBLE.some((p) => low.includes(p))) return "feasible";
  if (low.includes("automate") && !low.includes("not")) return "feasible";
  if (UNDECIDED.some((p) => low.includes(p))) return "undecided";
  return "undecided";
}

export function isAlreadyAutomatedDecision(decision: string | undefined): boolean {
  return (decision || "").trim().toLowerCase().includes("already automated");
}
