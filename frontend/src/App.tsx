import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { API_BASE, api, downloadBlob, wbEncode } from "./lib/api";
import {
  APP_LABELS,
  appForManualRow,
  automationFeasibility,
  flowKey,
  flowLabel,
  isAlreadyAutomatedDecision,
  treeFeatureLabel,
  workbookAppHint,
  workbookFeatureHint,
} from "./lib/taxonomy";
import {
  ALL_WORKBOOKS,
  type Automated,
  type Filters,
  type Manual,
  type Mapping,
  type Meta,
  type PagedRows,
  type StatLens,
  type TabKey,
  type Tracker,
  type WorkbookSummary,
} from "./lib/types";

const EMPTY_TRACKER: Tracker = { manual: [], automated: [], mapping: [], workbooks: [] };
const MANUAL_LENSES: StatLens[] = ["feasible", "not_feasible", "undecided", "yet_to_automate"];

type EditState = { tab: TabKey; index: number } | null;
type Draft = Record<string, string>;

const mapKey = (wb: string | undefined, id: string) => `${wb ?? ""}\u0000${id}`;

function tagWithWorkbook(t: Tracker, workbook: string): Tracker {
  return {
    ...t,
    manual: (t.manual || []).map((m) => ({ ...m, sourceWorkbook: workbook })),
    automated: (t.automated || []).map((a) => ({ ...a, sourceWorkbook: workbook })),
    mapping: (t.mapping || []).map((x) => ({ ...x, sourceWorkbook: workbook })),
  };
}

function blankManual(): Manual {
  return {
    id: "", module: "", story: "", title: "", preconditions: "", steps: "", expected: "",
    priority: "Medium", type: "Functional", decision: "Candidate", owner: "", notes: "",
  };
}

function blankAuto(): Automated {
  return {
    id: "", name: "", framework: "", path: "", tag: "", level: "", lastResult: "", lastRunDate: "",
    owner: "", notes: "",
  };
}

export default function App() {
  const [meta, setMeta] = useState<Meta | null>(null);
  const [summaries, setSummaries] = useState<WorkbookSummary[]>([]);
  const [wbOpen, setWbOpen] = useState(true);
  const [apiVersion, setApiVersion] = useState<number | null>(null);
  const [view, setView] = useState<string>(ALL_WORKBOOKS);
  const [tracker, setTracker] = useState<Tracker>(EMPTY_TRACKER);
  const [tab, setTab] = useState<TabKey>("manual");
  const [filters, setFilters] = useState<Filters>({ app: "all", flow: "all", q: "" });
  const [statLens, setStatLens] = useState<StatLens | null>(null);
  const [expanded, setExpanded] = useState<Set<string>>(new Set());
  const [edit, setEdit] = useState<EditState>(null);
  const [draft, setDraft] = useState<Draft>({});
  const [toastMsg, setToastMsg] = useState<string | null>(null);
  const [loaded, setLoaded] = useState(false);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(50);
  const [paged, setPaged] = useState<PagedRows | null>(null);
  const [rowsLoading, setRowsLoading] = useState(false);
  const toastTimer = useRef<number | undefined>(undefined);
  const dialogRef = useRef<HTMLDialogElement>(null);

  const toast = useCallback((msg: string) => {
    setToastMsg(msg);
    window.clearTimeout(toastTimer.current);
    toastTimer.current = window.setTimeout(() => setToastMsg(null), 3200);
  }, []);

  const isAll = view === ALL_WORKBOOKS;

  // ------------------------------------------------------------------ data loading

  const fetchTracker = useCallback(async (v: string): Promise<Tracker> => {
    if (v === ALL_WORKBOOKS) return api<Tracker>("/api/tracker/merged");
    const single = await api<Tracker>(`/api/workbooks/${wbEncode(v)}/tracker`);
    return tagWithWorkbook(single, v);
  }, []);

  const reloadTracker = useCallback(
    async (v: string = view) => {
      setTracker(await fetchTracker(v));
    },
    [fetchTracker, view],
  );

  const refreshMeta = useCallback(async () => {
    const [m, sums] = await Promise.all([
      api<Meta>("/api/meta"),
      api<WorkbookSummary[]>("/api/workbooks/summary").catch(() => [] as WorkbookSummary[]),
    ]);
    setMeta(m);
    setSummaries(sums);
    return m;
  }, []);

  useEffect(() => {
    (async () => {
      const m = await refreshMeta();
      try {
        const h = await api<{ apiVersion: number }>("/api/health");
        setApiVersion(h.apiVersion);
      } catch {
        setApiVersion(1);
      }
      const v = m.workbooks.length === 1 ? m.workbooks[0] : ALL_WORKBOOKS;
      setView(v);
      setTracker(await fetchTracker(v));
      setLoaded(true);
    })().catch((e) => toast(String(e.message || e)));
  }, [fetchTracker, refreshMeta, toast]);

  const persist = useCallback(
    async (next: Tracker) => {
      const body = JSON.stringify({ manual: next.manual, automated: next.automated, mapping: next.mapping });
      const headers = { "Content-Type": "application/json" };
      if (view === ALL_WORKBOOKS) {
        const res = await api<{ written?: string[] }>("/api/tracker/merged", { method: "PUT", headers, body });
        toast(`Saved ${(res.written || []).length} workbook(s)`);
      } else {
        await api(`/api/workbooks/${wbEncode(view)}/tracker`, { method: "PUT", headers, body });
        toast(`Saved ${view}`);
      }
      await refreshMeta();
    },
    [view, toast, refreshMeta],
  );

  // ------------------------------------------------------------------ derived data

  const mappedKeys = useMemo(
    () => new Set(tracker.mapping.map((x) => mapKey(x.sourceWorkbook, x.tcId))),
    [tracker.mapping],
  );
  const isManualMapped = useCallback((m: Manual) => mappedKeys.has(mapKey(m.sourceWorkbook, m.id)), [mappedKeys]);

  const isYetToAutomate = useCallback(
    (m: Manual) =>
      automationFeasibility(m.decision) === "feasible" &&
      !isAlreadyAutomatedDecision(m.decision) &&
      !isManualMapped(m),
    [isManualMapped],
  );

  const manualByKey = useMemo(() => {
    const map = new Map<string, Manual>();
    for (const m of tracker.manual) map.set(mapKey(m.sourceWorkbook, m.id), m);
    return map;
  }, [tracker.manual]);

  const autoToManual = useMemo(() => {
    const map = new Map<string, Manual>();
    for (const x of tracker.mapping) {
      const k = mapKey(x.sourceWorkbook, x.autoId);
      if (map.has(k)) continue;
      const m = manualByKey.get(mapKey(x.sourceWorkbook, x.tcId));
      if (m) map.set(k, m);
    }
    return map;
  }, [tracker.mapping, manualByKey]);

  const manualMatchesTaxonomy = useCallback(
    (row: Manual) => {
      if (filters.app !== "all" && appForManualRow(row) !== filters.app) return false;
      if (filters.flow !== "all" && flowKey(treeFeatureLabel(row)) !== flowKey(filters.flow)) return false;
      return true;
    },
    [filters.app, filters.flow],
  );

  const rowMatchesTaxonomy = useCallback(
    (row: Manual | Automated | Mapping, t: TabKey) => {
      if (filters.app === "all" && filters.flow === "all") return true;
      if (t === "manual") return manualMatchesTaxonomy(row as Manual);
      const linked =
        t === "mapping"
          ? manualByKey.get(mapKey(row.sourceWorkbook, (row as Mapping).tcId))
          : autoToManual.get(mapKey(row.sourceWorkbook, (row as Automated).id));
      if (linked) return manualMatchesTaxonomy(linked);
      if (filters.flow !== "all") return false;
      return filters.app !== "all" && workbookAppHint(row.sourceWorkbook) === filters.app;
    },
    [filters.app, filters.flow, manualMatchesTaxonomy, manualByKey, autoToManual],
  );

  const matchesBase = useCallback(
    (row: Manual | Automated | Mapping, t: TabKey) => {
      if (!isAll) {
        if (row.sourceWorkbook && row.sourceWorkbook !== view) return false;
      } else if (!rowMatchesTaxonomy(row, t)) return false;
      const q = filters.q.trim().toLowerCase();
      if (!q) return true;
      if (t === "manual") {
        const r = row as Manual;
        return `${r.id} ${r.title} ${r.module} ${r.sourceWorkbook || ""} ${r.decision || ""}`.toLowerCase().includes(q);
      }
      if (t === "automated") {
        const r = row as Automated;
        return `${r.id} ${r.name} ${r.path} ${r.sourceWorkbook || ""}`.toLowerCase().includes(q);
      }
      const r = row as Mapping;
      return `${r.autoId} ${r.tcId} ${r.checks} ${r.sourceWorkbook || ""}`.toLowerCase().includes(q);
    },
    [isAll, view, rowMatchesTaxonomy, filters.q],
  );

  const matchesLens = useCallback(
    (row: Manual | Automated | Mapping, t: TabKey) => {
      switch (statLens) {
        case null:
          return true;
        case "manual":
          return t === "manual";
        case "feasible":
        case "not_feasible":
        case "undecided":
          return t === "manual" && automationFeasibility((row as Manual).decision) === statLens;
        case "yet_to_automate":
          return t === "manual" && isYetToAutomate(row as Manual);
        case "automated":
          return t === "automated";
        case "mapping":
          return t === "mapping";
        default:
          return true;
      }
    },
    [statLens, isYetToAutomate],
  );

  const stats = useMemo(() => {
    const visible = tracker.manual.filter((m) => matchesBase(m, "manual"));
    let feasible = 0;
    let notFeasible = 0;
    let undecided = 0;
    let yet = 0;
    for (const m of visible) {
      const b = automationFeasibility(m.decision);
      if (b === "feasible") feasible += 1;
      else if (b === "not_feasible") notFeasible += 1;
      else undecided += 1;
      if (isYetToAutomate(m)) yet += 1;
    }
    return {
      manual: visible.length,
      feasible,
      notFeasible,
      undecided,
      yet,
      automated: tracker.automated.filter((r) => matchesBase(r, "automated")).length,
      mapping: tracker.mapping.filter((r) => matchesBase(r, "mapping")).length,
    };
  }, [tracker, matchesBase, isYetToAutomate]);

  const taxonomy = useMemo(() => {
    const byApp: Record<string, { total: number; flows: Record<string, number>; labels: Record<string, string> }> = {};
    for (const m of tracker.manual) {
      if (!isAll && m.sourceWorkbook !== view) continue;
      const app = appForManualRow(m);
      const node = (byApp[app] ||= { total: 0, flows: {}, labels: {} });
      node.total += 1;
      const label = treeFeatureLabel(m);
      const fk = flowKey(label);
      node.flows[fk] = (node.flows[fk] || 0) + 1;
      node.labels[fk] = label;
    }
    return byApp;
  }, [tracker.manual, isAll, view]);

  const totalManualInView = useMemo(
    () => tracker.manual.filter((m) => isAll || m.sourceWorkbook === view).length,
    [tracker.manual, isAll, view],
  );

  // Reset to page 1 whenever filters, tab, workbook, lens, or page size change.
  useEffect(() => {
    setPage(1);
  }, [view, tab, filters.app, filters.flow, filters.q, statLens, pageSize]);

  // Fetch the current page of rows from GET /api/tracker/rows.
  useEffect(() => {
    if (!loaded) return;
    let cancelled = false;
    setRowsLoading(true);
    const params = new URLSearchParams({
      tab,
      app: filters.app,
      flow: filters.flow,
      q: filters.q,
      page: String(page),
      size: String(pageSize),
    });
    if (!isAll) params.set("workbook", view);
    if (statLens) params.set("lens", statLens);

    api<PagedRows>(`/api/tracker/rows?${params.toString()}`)
      .then((res) => {
        if (!cancelled) setPaged(res);
      })
      .catch((e) => {
        if (!cancelled) toast(String(e.message || e));
      })
      .finally(() => {
        if (!cancelled) setRowsLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [loaded, tracker, view, isAll, tab, filters.app, filters.flow, filters.q, statLens, page, pageSize, toast]);

  const findRowIndex = (t: TabKey, row: Manual | Automated | Mapping): number => {
    if (t === "manual") {
      const m = row as Manual;
      return tracker.manual.findIndex(
        (x) => x.id === m.id && x.sourceWorkbook === m.sourceWorkbook && x.title === m.title,
      );
    }
    if (t === "automated") {
      const a = row as Automated;
      return tracker.automated.findIndex(
        (x) => x.id === a.id && x.sourceWorkbook === a.sourceWorkbook && x.name === a.name,
      );
    }
    const r = row as Mapping;
    return tracker.mapping.findIndex(
      (x) => x.autoId === r.autoId && x.tcId === r.tcId && x.sourceWorkbook === r.sourceWorkbook,
    );
  };

  const pageItems = paged?.items ?? [];
  const startOffset = paged ? (paged.page - 1) * paged.size : 0;

  // ------------------------------------------------------------------ helpers

  const selectedApp = filters.app !== "all" ? filters.app : null;
  const appLabel = selectedApp ? APP_LABELS[selectedApp] || selectedApp.toUpperCase() : null;

  const scopeDeleteLabel = (): string | null => {
    if (!selectedApp) return null;
    if (filters.flow !== "all") return `Delete ${appLabel} › ${flowLabel(filters.flow)}`;
    return `Delete all ${appLabel}`;
  };

  const pickWorkbookForNewRow = (appCode?: string): string => {
    const books = meta?.workbooks || [];
    const app = appCode || (filters.app !== "all" ? filters.app : "food");
    const hit = books.find((b) => workbookAppHint(b) === app || b.toLowerCase().includes(app));
    if (hit) return hit;
    if (!isAll) return view;
    return `${app}-tracker.xlsx`;
  };

  const isStatLensActive = (lens: StatLens) =>
    lens === "manual" ? tab === "manual" && (!statLens || statLens === "manual") : statLens === lens;

  const applyStatLens = (lens: StatLens) => {
    if (statLens === lens) {
      setStatLens(null);
      if (lens === "automated" || lens === "mapping") setTab("manual");
    } else {
      setStatLens(lens);
      setTab(lens === "automated" ? "automated" : lens === "mapping" ? "mapping" : "manual");
    }
  };

  const selectTab = (t: TabKey) => {
    setTab(t);
    if (t === "automated") setStatLens("automated");
    else if (t === "mapping") setStatLens("mapping");
    else setStatLens(statLens && MANUAL_LENSES.includes(statLens) ? statLens : "manual");
  };

  // ------------------------------------------------------------------ actions

  const changeView = async (v: string) => {
    setView(v);
    try {
      await reloadTracker(v);
    } catch (e: any) {
      toast(e.message);
    }
  };

  const onReload = () => reloadTracker().catch((e) => toast(e.message));

  const onRemoveWorkbook = async (wb: string) => {
    if (
      !confirm(
        `Remove the entire workbook?\n\n${wb}\n\nAll tabs (Manual TCs, Automated Tests, Mapping) in this workbook will be deleted. This cannot be undone.`,
      )
    )
      return;
    try {
      await api(`/api/workbooks/${wbEncode(wb)}`, { method: "DELETE" });
      setView(ALL_WORKBOOKS);
      await refreshMeta();
      setTracker(await fetchTracker(ALL_WORKBOOKS));
      toast(`Removed workbook ${wb}`);
    } catch (e: any) {
      toast(`Remove failed: ${e.message}`);
    }
  };

  const onRemoveAll = async () => {
    const books = meta?.workbooks || [];
    if (!books.length) return;
    if (!confirm(`Remove every test case workbook?\n\n${books.length} workbook(s):\n${books.join("\n")}\n\nThis cannot be undone.`))
      return;
    try {
      const res = await api<{ deleted?: string[] }>("/api/workbooks", { method: "DELETE" });
      setView(ALL_WORKBOOKS);
      await refreshMeta();
      setTracker(await fetchTracker(ALL_WORKBOOKS));
      toast(`Removed ${(res.deleted || []).length} workbook(s)`);
    } catch (e: any) {
      toast(e.message);
    }
  };

  const onDeleteScope = async () => {
    if (!selectedApp) return;
    const qs = filters.flow !== "all" ? `?feature=${encodeURIComponent(filters.flow)}` : "";
    try {
      const preview = await api<{ counts?: Record<string, number> }>(
        `/api/apps/${encodeURIComponent(selectedApp)}/data-scope${qs}`,
      );
      const c = preview.counts || {};
      const ok = confirm(
        `Remove test data for this scope?\n\n${scopeDeleteLabel()}\n• ${c.manual ?? 0} manual TC(s)\n• ${c.mapping ?? 0} mapping link(s)\n• ${c.automated ?? 0} automated row(s) with no links left\n\nThis cannot be undone.`,
      );
      if (!ok) return;
      const res = await api<{ deleted?: Record<string, number> }>(
        `/api/apps/${encodeURIComponent(selectedApp)}/data-scope${qs}`,
        { method: "DELETE" },
      );
      const d = res.deleted || {};
      await refreshMeta();
      await reloadTracker();
      toast(`Deleted ${d.manual ?? 0} manual, ${d.mapping ?? 0} mapping, ${d.automated ?? 0} automated`);
    } catch (e: any) {
      toast(e.message);
    }
  };

  const onExportWorkbook = async (wb: string) => {
    try {
      await downloadBlob(`/api/workbooks/${wbEncode(wb)}/export-xlsx`, wb);
    } catch (e: any) {
      toast(`Export failed: ${e.message}`);
    }
  };

  const onExport = async () => {
    let path: string;
    let filename: string;
    if (!isAll) {
      path = `/api/workbooks/${wbEncode(view)}/export-xlsx`;
      filename = view;
    } else if (selectedApp) {
      path = `/api/apps/${encodeURIComponent(selectedApp)}/export-xlsx`;
      filename = `${selectedApp}-tracker.xlsx`;
    } else {
      const wb = meta?.defaultWorkbook || meta?.workbooks?.[0];
      if (!wb) {
        toast("Nothing to export yet");
        return;
      }
      path = `/api/workbooks/${wbEncode(wb)}/export-xlsx`;
      filename = wb;
    }
    try {
      await downloadBlob(path, filename);
      if (selectedApp) toast(`Exported ${appLabel} → ${filename}`);
    } catch (e: any) {
      toast(`Export failed: ${e.message}`);
    }
  };

  const onImport = async (file: File | undefined, input: HTMLInputElement) => {
    if (!file) return;
    try {
      const app = selectedApp || workbookAppHint(file.name);
      if (!app) {
        toast("Select an app in the coverage tree, or use a filename with the app name (e.g. toing-…, cbcc-…).");
        return;
      }
      const fd = new FormData();
      fd.append("file", file);
      fd.append("app", app);
      const res = await api<{ workbook?: string; counts?: Record<string, number> }>("/api/import-xlsx", {
        method: "POST",
        body: fd,
      });
      const wb = res.workbook || file.name;
      await refreshMeta();
      // Stay on the merged view so the coverage tree keeps every app/feature (not just the new file),
      // then jump to the imported app + feature inside it.
      const merged = await fetchTracker(ALL_WORKBOOKS);
      const wbRows = merged.manual.filter((m) => m.sourceWorkbook === wb);
      const targetApp = wbRows.length ? appForManualRow(wbRows[0]) : app;
      const features = new Set(wbRows.map((m) => treeFeatureLabel(m)));
      setView(ALL_WORKBOOKS);
      setTracker(merged);
      setTab("manual");
      setStatLens(null);
      setFilters((f) => ({
        ...f,
        app: targetApp,
        flow: features.size === 1 ? Array.from(features)[0] : "all",
      }));
      setExpanded((prev) => new Set(prev).add(`app:${targetApp}`));
      const c = res.counts || {};
      toast(`Import OK → ${wb} (${c.manual ?? "?"} manual, ${c.automated ?? "?"} auto, ${c.mapping ?? "?"} links).`);
    } catch (e: any) {
      toast(`Import failed: ${e.message}`);
    } finally {
      input.value = "";
    }
  };

  // ------------------------------------------------------------------ editor

  const openEditor = (t: TabKey, index: number) => {
    let d: Draft;
    if (t === "manual") {
      const r = index >= 0 ? tracker.manual[index] : blankManual();
      d = { ...r } as unknown as Draft;
    } else if (t === "automated") {
      const r = index >= 0 ? tracker.automated[index] : blankAuto();
      d = { ...r } as unknown as Draft;
    } else {
      const r = index >= 0 ? tracker.mapping[index] : { autoId: "", tcId: "", checks: "" };
      d = { ...r } as unknown as Draft;
    }
    setDraft(d);
    setEdit({ tab: t, index });
  };

  useEffect(() => {
    const dlg = dialogRef.current;
    if (!dlg) return;
    if (edit && !dlg.open) dlg.showModal();
    if (!edit && dlg.open) dlg.close();
  }, [edit]);

  const setField = (k: string, v: string) => setDraft((d) => ({ ...d, [k]: v }));

  const saveEditor = (ev: React.FormEvent) => {
    ev.preventDefault();
    if (!edit) return;
    const { tab: t, index } = edit;
    const row: any = Object.fromEntries(Object.entries(draft).map(([k, v]) => [k, (v ?? "").trim()]));
    if (t === "manual") {
      if (!row.id || !row.title) return toast("TC ID and title are required");
      row.type = row.type || "Functional";
    }
    if (t === "automated" && (!row.id || !row.name)) return toast("Auto ID and test name are required");
    if (t === "mapping" && (!row.autoId || !row.tcId)) return toast("Both IDs are required");

    const list = [...tracker[t]] as any[];
    if (index >= 0) {
      row.sourceWorkbook = list[index].sourceWorkbook || pickWorkbookForNewRow();
      list[index] = row;
    } else {
      row.sourceWorkbook = row.sourceWorkbook || (!isAll ? view : pickWorkbookForNewRow());
      list.push(row);
    }
    const next = { ...tracker, [t]: list } as Tracker;
    setTracker(next);
    setEdit(null);
    persist(next).catch((e) => toast(e.message));
  };

  const deleteEditor = () => {
    if (!edit || edit.index < 0) return;
    const list = [...tracker[edit.tab]] as any[];
    list.splice(edit.index, 1);
    const next = { ...tracker, [edit.tab]: list } as Tracker;
    setTracker(next);
    setEdit(null);
    persist(next).catch((e) => toast(e.message));
  };

  // ------------------------------------------------------------------ render helpers

  const books = meta?.workbooks || [];

  const bannerWarn = apiVersion !== null && apiVersion < 5;
  const wbTotals = useMemo(
    () =>
      summaries.reduce(
        (t, w) => ({ manual: t.manual + w.manual, automated: t.automated + w.automated, mapping: t.mapping + w.mapping }),
        { manual: 0, automated: 0, mapping: 0 },
      ),
    [summaries],
  );

  const statCard = (lens: StatLens, count: number, label: string, muted = false) => (
    <button
      type="button"
      className={`stat stat-pick${muted ? " stat-muted" : ""}${isStatLensActive(lens) ? " active" : ""}`}
      title="Filter table"
      onClick={() => applyStatLens(lens)}
    >
      <strong>{count}</strong>
      <span>{label}</span>
    </button>
  );

  const importLabel = appLabel ? `Import ${appLabel} .xlsx` : "Import .xlsx (select app in tree)";
  const exportLabel = !isAll ? `Export ${view}` : appLabel ? `Export ${appLabel} slice` : "Export .xlsx";
  const delLabel = scopeDeleteLabel();

  const tcOptions = tracker.manual.map((m) => m.id);
  const autoOptions = tracker.automated.map((a) => a.id);

  const field = (label: string, key: string, opts: { textarea?: boolean; rows?: number } = {}) => (
    <div className="field" key={key}>
      <label htmlFor={`f-${key}`}>{label}</label>
      {opts.textarea ? (
        <textarea id={`f-${key}`} rows={opts.rows || 4} value={draft[key] ?? ""} onChange={(e) => setField(key, e.target.value)} />
      ) : (
        <input id={`f-${key}`} type="text" value={draft[key] ?? ""} onChange={(e) => setField(key, e.target.value)} />
      )}
    </div>
  );

  const editorTitle = () => {
    if (!edit) return "Edit";
    const isNew = edit.index < 0;
    if (edit.tab === "manual") return isNew ? "New manual TC" : `Edit ${draft.id}`;
    if (edit.tab === "automated") return isNew ? "New automated test" : `Edit ${draft.id}`;
    return isNew ? "New mapping" : "Edit mapping";
  };

  return (
    <>
      <header className="top">
        <div className="brand">
          <h1>Test Case Tracker</h1>
          <p className="muted">
            Manual TCs · Automated Tests · Mapping — stored in PostgreSQL (import / export as <code>.xlsx</code>; edits save
            automatically)
          </p>
        </div>
        <div className="workbook-bar">
          <label className="label" htmlFor="workbook-select">
            View
          </label>
          <select id="workbook-select" value={view} onChange={(e) => changeView(e.target.value)}>
            <option value={ALL_WORKBOOKS}>All workbooks (merged)</option>
            {books.map((b) => (
              <option key={b} value={b}>
                {b}
              </option>
            ))}
          </select>
          <button className="btn secondary" type="button" onClick={onReload}>
            Reload
          </button>
          {!isAll && (
            <button className="btn danger" type="button" onClick={() => onRemoveWorkbook(view)}>
              Remove {view}
            </button>
          )}
          {books.length > 0 && (
            <button className="btn danger ghost" type="button" title="Delete every workbook" onClick={onRemoveAll}>
              Remove all workbooks
            </button>
          )}
        </div>
        <div className="toolbar">
          <label className="btn secondary" title="Select an app in the tree for app-scoped import">
            <span>{importLabel}</span>
            <input
              type="file"
              hidden
              accept=".xlsx,.xlsm,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
              onChange={(e) => onImport(e.target.files?.[0], e.target)}
            />
          </label>
          <button className="btn secondary" type="button" title="Select an app in the tree for app-scoped export" onClick={onExport}>
            {exportLabel}
          </button>
        </div>
      </header>

      {loaded && bannerWarn && (
        <section className="source-banner card warn">
          <strong>Server is out of date.</strong> Restart the tracker API so remove / import / delete work, then hard-refresh.
        </section>
      )}

      {loaded && (
        <section className="wb-panel card">
          <div className="wb-head">
            <div>
              <strong>Workbooks</strong>
              <span className="muted wb-sub">
                {summaries.length} file{summaries.length === 1 ? "" : "s"} · {wbTotals.manual} manual TCs · {wbTotals.automated}{" "}
                automated · {wbTotals.mapping} mappings
              </span>
            </div>
            <button type="button" className="btn secondary wb-toggle" onClick={() => setWbOpen((o) => !o)}>
              {wbOpen ? "Hide list" : "Show list"}
            </button>
          </div>
          {wbOpen && (
            <div className="wb-table" role="table" aria-label="Workbooks">
              <div className="wb-row wb-row-head" role="row">
                <span>Workbook</span>
                <span>App</span>
                <span className="num">Manual</span>
                <span className="num">Automated</span>
                <span className="num">Mapping</span>
                <span>Imported</span>
                <span className="wb-actions-col">Actions</span>
              </div>
              <div
                className={`wb-row wb-row-all${isAll ? " active" : ""}`}
                role="row"
                tabIndex={0}
                onClick={() => changeView(ALL_WORKBOOKS)}
                onKeyDown={(e) => e.key === "Enter" && changeView(ALL_WORKBOOKS)}
              >
                <span className="wb-name">
                  <strong>All workbooks</strong>
                  <small className="muted">Merged view · coverage tree across every file</small>
                </span>
                <span />
                <span className="num">{wbTotals.manual}</span>
                <span className="num">{wbTotals.automated}</span>
                <span className="num">{wbTotals.mapping}</span>
                <span />
                <span className="wb-actions-col" />
              </div>
              {summaries.length === 0 && <p className="empty">No workbooks yet — import an .xlsx to get started.</p>}
              {summaries.map((w) => {
                const app = workbookAppHint(w.name);
                const feature = workbookFeatureHint(w.name);
                const isEmpty = w.manual + w.automated + w.mapping === 0;
                return (
                  <div
                    key={w.name}
                    className={`wb-row${view === w.name ? " active" : ""}${isEmpty ? " empty-row" : ""}`}
                    role="row"
                    tabIndex={0}
                    onClick={() => changeView(w.name)}
                    onKeyDown={(e) => e.key === "Enter" && changeView(w.name)}
                  >
                    <span className="wb-name">
                      <strong title={w.name}>{w.name}</strong>
                      <small className="muted">{feature ? `Feature: ${feature}` : "No feature in file name"}</small>
                    </span>
                    <span>
                      {app ? <span className={`app-badge app-${app}`}>{APP_LABELS[app] || app}</span> : <span className="muted">—</span>}
                    </span>
                    <span className="num">{w.manual}</span>
                    <span className="num">{w.automated}</span>
                    <span className="num">{w.mapping}</span>
                    <span className="muted wb-date">
                      {w.createdAt ? new Date(w.createdAt).toLocaleDateString(undefined, { day: "numeric", month: "short", year: "numeric" }) : "—"}
                      {isEmpty && <span className="badge-empty">empty</span>}
                    </span>
                    <span className="wb-actions-col" onClick={(e) => e.stopPropagation()}>
                      <button type="button" className="btn secondary small" onClick={() => changeView(w.name)}>
                        View
                      </button>
                      <button type="button" className="btn secondary small" onClick={() => onExportWorkbook(w.name)}>
                        Export
                      </button>
                      <button type="button" className="btn danger small" onClick={() => onRemoveWorkbook(w.name)}>
                        Remove
                      </button>
                    </span>
                  </div>
                );
              })}
            </div>
          )}
        </section>
      )}

      <div className="layout">
        <aside className="taxonomy card" aria-label="Apps and flows">
          <div className="taxonomy-head">
            <span className="label">Coverage tree</span>
            <p className="muted">App → feature (from upload file name)</p>
          </div>
          <nav className="tree-root">
            <div className="tree-row">
              <button type="button" className="tree-toggle placeholder" aria-hidden="true">
                ▶
              </button>
              <button
                type="button"
                className={`tree-pick${filters.app === "all" && filters.flow === "all" ? " active" : ""}`}
                onClick={() => setFilters((f) => ({ ...f, app: "all", flow: "all" }))}
              >
                <span className="tree-title">All apps</span>
                <span className="count">{totalManualInView}</span>
              </button>
            </div>
            <ul>
              {(meta?.apps || []).map(({ code, label }) => {
                const node = taxonomy[code] || { total: 0, flows: {}, labels: {} };
                const key = `app:${code}`;
                const flows = Object.entries(node.flows)
                  .map(([fk, count]) => ({ fk, label: node.labels[fk] || fk, count }))
                  .sort((a, b) => a.label.localeCompare(b.label, undefined, { sensitivity: "base" }));
                const open = expanded.has(key) || filters.app === code;
                const hasChildren = flows.length > 0;
                return (
                  <li key={code}>
                    <div className="tree-row">
                      <button
                        type="button"
                        className={`tree-toggle${hasChildren ? "" : " placeholder"}`}
                        aria-expanded={open}
                        onClick={() =>
                          setExpanded((prev) => {
                            const next = new Set(prev);
                            if (open) next.delete(key);
                            else next.add(key);
                            return next;
                          })
                        }
                      >
                        {open ? "▼" : "▶"}
                      </button>
                      <button
                        type="button"
                        className={`tree-pick${filters.app === code && filters.flow === "all" ? " active" : ""}`}
                        onClick={() => {
                          setFilters((f) => ({ ...f, app: code, flow: "all" }));
                          setExpanded((prev) => new Set(prev).add(key));
                        }}
                      >
                        <span className="tree-title">{label}</span>
                        <span className="count">{node.total}</span>
                      </button>
                    </div>
                    {open && (
                      <ul>
                        {flows.length ? (
                          flows.map(({ label: flowName, count }) => {
                            const active =
                              filters.app === code && filters.flow !== "all" && flowKey(filters.flow) === flowKey(flowName);
                            return (
                              <li key={flowName}>
                                <div className="tree-row">
                                  <button type="button" className="tree-toggle placeholder" aria-hidden="true">
                                    ▶
                                  </button>
                                  <button
                                    type="button"
                                    className={`tree-pick${active ? " active" : ""}`}
                                    onClick={() => {
                                      setFilters((f) => ({ ...f, app: code, flow: flowName }));
                                      setExpanded((prev) => new Set(prev).add(key));
                                    }}
                                  >
                                    <span className="tree-title">{flowName}</span>
                                    <span className="count">{count}</span>
                                  </button>
                                </div>
                              </li>
                            );
                          })
                        ) : (
                          <li>
                            <p className="muted" style={{ margin: "0.25rem 0 0.35rem 0.45rem", fontSize: "0.72rem" }}>
                              No features yet — import or add rows.
                            </p>
                          </li>
                        )}
                      </ul>
                    )}
                  </li>
                );
              })}
            </ul>
          </nav>
        </aside>

        <div className="main-col">
          <section className="stats">
            {statCard("manual", stats.manual, "Manual TCs (filtered)")}
            {statCard("feasible", stats.feasible, "Auto feasible (filtered)")}
            {statCard("not_feasible", stats.notFeasible, "Auto not feasible (filtered)")}
            {statCard("undecided", stats.undecided, "Pending / unset (filtered)", true)}
            {statCard("yet_to_automate", stats.yet, "Yet to be automated (filtered)")}
            {statCard("automated", stats.automated, "Automated (filtered)")}
            {statCard("mapping", stats.mapping, "Mapping (filtered)")}
          </section>

          <section className="filters card">
            <div className="taxonomy-breadcrumb">
              {filters.app === "all" ? (
                <>
                  Showing <span className="muted">all apps and flows</span>
                </>
              ) : (
                <>
                  {appLabel}
                  {filters.flow !== "all" && (
                    <>
                      {" "}
                      <span className="muted">›</span> {flowLabel(filters.flow)}
                    </>
                  )}
                </>
              )}
            </div>
            {delLabel && (
              <button className="btn danger" type="button" onClick={onDeleteScope}>
                {delLabel}
              </button>
            )}
            <div className="filter-group grow">
              <span className="label">Search</span>
              <input
                type="search"
                placeholder="TC ID, title, module, test name…"
                value={filters.q}
                onChange={(e) => setFilters((f) => ({ ...f, q: e.target.value }))}
              />
            </div>
          </section>

          <nav className="tabs card">
            {(
              [
                ["manual", "Manual TCs"],
                ["automated", "Automated Tests"],
                ["mapping", "Mapping"],
              ] as [TabKey, string][]
            ).map(([k, label]) => (
              <button key={k} type="button" className={`tab${tab === k ? " active" : ""}`} onClick={() => selectTab(k)}>
                {label}
              </button>
            ))}
            <button className="tab-add" type="button" onClick={() => openEditor(tab, -1)}>
              + Add row
            </button>
          </nav>

          <main className="card table-wrap">
            <div>
              {pageItems.length === 0 ? (
                <p className="empty">
                  {rowsLoading
                    ? "Loading…"
                    : tab === "manual"
                      ? "No manual test cases match these filters."
                      : tab === "automated"
                        ? "No automated tests match."
                        : "No mapping rows match."}
                </p>
              ) : tab === "manual" ? (
                <table>
                  <thead>
                    <tr>
                      <th className="col-sno">S.No</th>
                      <th>TC ID</th>
                      <th>Module</th>
                      <th>Title</th>
                      {isAll && <th>File</th>}
                      <th>Automation decision</th>
                      <th>Priority</th>
                      <th>Mapped</th>
                    </tr>
                  </thead>
                  <tbody>
                    {pageItems.map((r, n) => {
                      const m = r as Manual;
                      return (
                        <tr
                          key={`${m.sourceWorkbook}-${m.id}-${n}`}
                          className="row-click"
                          onClick={() => openEditor("manual", findRowIndex("manual", m))}
                        >
                          <td className="col-sno muted">{startOffset + n + 1}</td>
                          <td>
                            <code>{m.id}</code>
                          </td>
                          <td className="module-cell">{m.module || ""}</td>
                          <td>{m.title}</td>
                          {isAll && (
                            <td className="muted" style={{ fontSize: 10 }}>
                              {m.sourceWorkbook || "—"}
                            </td>
                          )}
                          <td>{m.decision || "—"}</td>
                          <td>{m.priority || "—"}</td>
                          <td>{isManualMapped(m) ? "✓" : "—"}</td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              ) : tab === "automated" ? (
                <table>
                  <thead>
                    <tr>
                      <th className="col-sno">S.No</th>
                      <th>Auto ID</th>
                      <th>Test name</th>
                      <th>File</th>
                      <th>Framework</th>
                      <th>Path</th>
                      <th>Last result</th>
                    </tr>
                  </thead>
                  <tbody>
                    {pageItems.map((r, n) => {
                      const a = r as Automated;
                      return (
                        <tr
                          key={`${a.sourceWorkbook}-${a.id}-${n}`}
                          className="row-click"
                          onClick={() => openEditor("automated", findRowIndex("automated", a))}
                        >
                          <td className="col-sno muted">{startOffset + n + 1}</td>
                          <td>
                            <code>{a.id}</code>
                          </td>
                          <td>{a.name}</td>
                          <td className="muted">{a.sourceWorkbook || "—"}</td>
                          <td>{a.framework || "—"}</td>
                          <td className="muted">{a.path || "—"}</td>
                          <td>{a.lastResult || "—"}</td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              ) : (
                <table>
                  <thead>
                    <tr>
                      <th className="col-sno">S.No</th>
                      <th>Auto ID</th>
                      <th>Manual TC ID</th>
                      <th>File</th>
                      <th>Checks</th>
                    </tr>
                  </thead>
                  <tbody>
                    {pageItems.map((r, n) => {
                      const x = r as Mapping;
                      return (
                        <tr
                          key={`${x.sourceWorkbook}-${x.autoId}-${x.tcId}-${n}`}
                          className="row-click"
                          onClick={() => openEditor("mapping", findRowIndex("mapping", x))}
                        >
                          <td className="col-sno muted">{startOffset + n + 1}</td>
                          <td>
                            <code>{x.autoId}</code>
                          </td>
                          <td>
                            <code>{x.tcId}</code>
                          </td>
                          <td className="muted">{x.sourceWorkbook || "—"}</td>
                          <td>{x.checks}</td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              )}
            </div>
            {paged && paged.totalItems > 0 && (
              <div className="pager">
                <span className="muted">
                  Showing {startOffset + 1}–{Math.min(startOffset + pageItems.length, paged.totalItems)} of{" "}
                  {paged.totalItems}
                </span>
                <div className="pager-controls">
                  <label className="pager-size muted">
                    Rows
                    <select value={pageSize} onChange={(e) => setPageSize(Number(e.target.value))}>
                      {[25, 50, 100, 200].map((n) => (
                        <option key={n} value={n}>
                          {n}
                        </option>
                      ))}
                    </select>
                  </label>
                  <button
                    type="button"
                    className="btn secondary small"
                    disabled={!paged.hasPrev || rowsLoading}
                    onClick={() => setPage((p) => Math.max(1, p - 1))}
                  >
                    Prev
                  </button>
                  <span className="pager-page">
                    Page {paged.page} / {paged.totalPages}
                  </span>
                  <button
                    type="button"
                    className="btn secondary small"
                    disabled={!paged.hasNext || rowsLoading}
                    onClick={() => setPage((p) => p + 1)}
                  >
                    Next
                  </button>
                </div>
              </div>
            )}
          </main>
        </div>
      </div>

      <dialog id="editor" ref={dialogRef} onClose={() => setEdit(null)}>
        <form id="editor-form" onSubmit={saveEditor}>
          <header className="editor-head">
            <h2>{editorTitle()}</h2>
            <button type="button" className="icon" aria-label="Close" onClick={() => setEdit(null)}>
              ×
            </button>
          </header>
          <div className="editor-body">
            {edit?.tab === "manual" && (
              <>
                {field("TC ID", "id")}
                {field("Module (as in sheet)", "module", { textarea: true, rows: 2 })}
                {field("Requirement / Story ID", "story")}
                {field("Title", "title")}
                {field("Preconditions", "preconditions", { textarea: true })}
                {field("Steps", "steps", { textarea: true, rows: 6 })}
                {field("Expected result", "expected", { textarea: true })}
                {field("Priority", "priority")}
                {field("Type", "type")}
                {field("Automation decision", "decision")}
                {field("Owner", "owner")}
                {field("Notes", "notes", { textarea: true })}
              </>
            )}
            {edit?.tab === "automated" && (
              <>
                {field("Auto ID", "id")}
                {field("Test name", "name")}
                {field("Framework", "framework")}
                {field("Script / feature path", "path")}
                {field("Suite / tag", "tag")}
                {field("Test level", "level")}
                {field("Last run result", "lastResult")}
                {field("Last run date", "lastRunDate")}
                {field("Owner", "owner")}
                {field("Notes", "notes", { textarea: true })}
              </>
            )}
            {edit?.tab === "mapping" && (
              <>
                <div className="field">
                  <label htmlFor="f-tcId">Manual TC ID</label>
                  <input
                    id="f-tcId"
                    list="tc-ids"
                    value={draft.tcId ?? ""}
                    onChange={(e) => setField("tcId", e.target.value)}
                  />
                  <datalist id="tc-ids">
                    {tcOptions.map((id, i) => (
                      <option key={`${id}-${i}`} value={id} />
                    ))}
                  </datalist>
                </div>
                <div className="field">
                  <label htmlFor="f-autoId">Auto ID</label>
                  <input
                    id="f-autoId"
                    list="auto-ids"
                    value={draft.autoId ?? ""}
                    onChange={(e) => setField("autoId", e.target.value)}
                  />
                  <datalist id="auto-ids">
                    {autoOptions.map((id, i) => (
                      <option key={`${id}-${i}`} value={id} />
                    ))}
                  </datalist>
                </div>
                {field("What the automated test checks", "checks", { textarea: true, rows: 4 })}
              </>
            )}
          </div>
          <footer className="editor-foot">
            {edit && edit.index >= 0 && (
              <button type="button" className="btn danger ghost" onClick={deleteEditor}>
                Delete
              </button>
            )}
            <span className="spacer" />
            <button type="button" className="btn secondary" onClick={() => setEdit(null)}>
              Cancel
            </button>
            <button type="submit" className="btn primary">
              Save
            </button>
          </footer>
        </form>
      </dialog>

      {toastMsg && <div className="toast">{toastMsg}</div>}
    </>
  );
}
