CREATE TABLE workbook (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(255) NOT NULL UNIQUE,
    created_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);

CREATE TABLE manual_tc (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    workbook_id         BIGINT NOT NULL,
    tc_id               VARCHAR(128) NOT NULL,
    module              TEXT NOT NULL DEFAULT (''),
    story               TEXT NOT NULL DEFAULT (''),
    title               TEXT NOT NULL DEFAULT (''),
    preconditions       TEXT NOT NULL DEFAULT (''),
    steps               TEXT NOT NULL DEFAULT (''),
    expected_result     TEXT NOT NULL DEFAULT (''),
    priority            VARCHAR(32) NOT NULL DEFAULT '',
    type                VARCHAR(64) NOT NULL DEFAULT 'Functional',
    automation_decision TEXT NOT NULL DEFAULT (''),
    owner               VARCHAR(128) NOT NULL DEFAULT '',
    notes               TEXT NOT NULL DEFAULT (''),
    CONSTRAINT uq_manual_tc_workbook_tc UNIQUE (workbook_id, tc_id),
    CONSTRAINT fk_manual_tc_workbook FOREIGN KEY (workbook_id) REFERENCES workbook (id) ON DELETE CASCADE
);

CREATE TABLE automated_test (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    workbook_id   BIGINT NOT NULL,
    auto_id       VARCHAR(128) NOT NULL,
    name          TEXT NOT NULL DEFAULT (''),
    framework     VARCHAR(128) NOT NULL DEFAULT '',
    script_path   TEXT NOT NULL DEFAULT (''),
    suite_tag     VARCHAR(128) NOT NULL DEFAULT '',
    test_level    VARCHAR(64) NOT NULL DEFAULT '',
    last_result   VARCHAR(64) NOT NULL DEFAULT '',
    last_run_date VARCHAR(64) NOT NULL DEFAULT '',
    owner         VARCHAR(128) NOT NULL DEFAULT '',
    notes         TEXT NOT NULL DEFAULT (''),
    CONSTRAINT uq_automated_test_workbook_auto UNIQUE (workbook_id, auto_id),
    CONSTRAINT fk_automated_test_workbook FOREIGN KEY (workbook_id) REFERENCES workbook (id) ON DELETE CASCADE
);

CREATE TABLE mapping_row (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    workbook_id BIGINT NOT NULL,
    auto_id     VARCHAR(128) NOT NULL,
    tc_id       VARCHAR(128) NOT NULL,
    checks      TEXT NOT NULL DEFAULT (''),
    CONSTRAINT uq_mapping_row_workbook_auto_tc UNIQUE (workbook_id, auto_id, tc_id),
    CONSTRAINT fk_mapping_row_workbook FOREIGN KEY (workbook_id) REFERENCES workbook (id) ON DELETE CASCADE
);

CREATE INDEX idx_manual_tc_workbook ON manual_tc (workbook_id);
CREATE INDEX idx_automated_test_workbook ON automated_test (workbook_id);
CREATE INDEX idx_mapping_row_workbook ON mapping_row (workbook_id);
