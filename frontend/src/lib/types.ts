export type Manual = {
  id: string;
  module: string;
  story: string;
  title: string;
  preconditions: string;
  steps: string;
  expected: string;
  priority: string;
  type: string;
  decision: string;
  owner: string;
  notes: string;
  sourceWorkbook?: string;
};

export type Automated = {
  id: string;
  name: string;
  framework: string;
  path: string;
  tag: string;
  level: string;
  lastResult: string;
  lastRunDate: string;
  owner: string;
  notes: string;
  sourceWorkbook?: string;
};

export type Mapping = {
  autoId: string;
  tcId: string;
  checks: string;
  sourceWorkbook?: string;
};

export type Tracker = {
  manual: Manual[];
  automated: Automated[];
  mapping: Mapping[];
  workbooks?: string[];
  perWorkbook?: Record<string, { manual: number; automated: number; mapping: number }>;
  merged?: boolean;
};

export type Meta = {
  apps: { code: string; label: string }[];
  defaultWorkbook?: string;
  workbooks: string[];
};

export type TabKey = "manual" | "automated" | "mapping";

export type StatLens =
  | "manual"
  | "feasible"
  | "not_feasible"
  | "undecided"
  | "yet_to_automate"
  | "automated"
  | "mapping";

export type Filters = { app: string; flow: string; q: string };

export const ALL_WORKBOOKS = "__all__";

export type WorkbookSummary = {
  name: string;
  manual: number;
  automated: number;
  mapping: number;
  createdAt?: string;
};

export type PagedRows<T = Manual | Automated | Mapping> = {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
  hasNext: boolean;
  hasPrev: boolean;
};
