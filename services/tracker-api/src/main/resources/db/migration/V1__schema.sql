CREATE TABLE workbook (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE manual_tc (
    id              BIGSERIAL PRIMARY KEY,
    workbook_id     BIGINT NOT NULL REFERENCES workbook (id) ON DELETE CASCADE,
    tc_id           VARCHAR(128) NOT NULL,
    module          TEXT NOT NULL DEFAULT '',
    story           TEXT NOT NULL DEFAULT '',
    title           TEXT NOT NULL DEFAULT '',
    preconditions   TEXT NOT NULL DEFAULT '',
    steps           TEXT NOT NULL DEFAULT '',
    expected_result TEXT NOT NULL DEFAULT '',
    priority        VARCHAR(32) NOT NULL DEFAULT '',
    type            VARCHAR(64) NOT NULL DEFAULT 'Functional',
    automation_decision TEXT NOT NULL DEFAULT '',
    owner           VARCHAR(128) NOT NULL DEFAULT '',
    notes           TEXT NOT NULL DEFAULT '',
    UNIQUE (workbook_id, tc_id)
);

CREATE TABLE automated_test (
    id          BIGSERIAL PRIMARY KEY,
    workbook_id BIGINT NOT NULL REFERENCES workbook (id) ON DELETE CASCADE,
    auto_id     VARCHAR(128) NOT NULL,
    name        TEXT NOT NULL DEFAULT '',
    framework   VARCHAR(128) NOT NULL DEFAULT '',
    script_path TEXT NOT NULL DEFAULT '',
    suite_tag   VARCHAR(128) NOT NULL DEFAULT '',
    test_level  VARCHAR(64) NOT NULL DEFAULT '',
    last_result VARCHAR(64) NOT NULL DEFAULT '',
    last_run_date VARCHAR(64) NOT NULL DEFAULT '',
    owner       VARCHAR(128) NOT NULL DEFAULT '',
    notes       TEXT NOT NULL DEFAULT '',
    UNIQUE (workbook_id, auto_id)
);

CREATE TABLE mapping_row (
    id          BIGSERIAL PRIMARY KEY,
    workbook_id BIGINT NOT NULL REFERENCES workbook (id) ON DELETE CASCADE,
    auto_id     VARCHAR(128) NOT NULL,
    tc_id       VARCHAR(128) NOT NULL,
    checks      TEXT NOT NULL DEFAULT '',
    UNIQUE (workbook_id, auto_id, tc_id)
);

CREATE INDEX idx_manual_tc_workbook ON manual_tc (workbook_id);
CREATE INDEX idx_automated_test_workbook ON automated_test (workbook_id);
CREATE INDEX idx_mapping_row_workbook ON mapping_row (workbook_id);