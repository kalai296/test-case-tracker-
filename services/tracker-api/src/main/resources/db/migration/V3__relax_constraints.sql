-- Imported workbooks may contain duplicate IDs and long cell values; mirror .xlsx semantics.
ALTER TABLE manual_tc DROP INDEX uq_manual_tc_workbook_tc;
ALTER TABLE automated_test DROP INDEX uq_automated_test_workbook_auto;
ALTER TABLE mapping_row DROP INDEX uq_mapping_row_workbook_auto_tc;

ALTER TABLE manual_tc
    MODIFY COLUMN tc_id TEXT NOT NULL,
    MODIFY COLUMN priority TEXT NOT NULL DEFAULT (''),
    MODIFY COLUMN type TEXT NOT NULL DEFAULT ('Functional'),
    MODIFY COLUMN owner TEXT NOT NULL DEFAULT ('');

ALTER TABLE automated_test
    MODIFY COLUMN auto_id TEXT NOT NULL,
    MODIFY COLUMN framework TEXT NOT NULL DEFAULT (''),
    MODIFY COLUMN suite_tag TEXT NOT NULL DEFAULT (''),
    MODIFY COLUMN test_level TEXT NOT NULL DEFAULT (''),
    MODIFY COLUMN last_result TEXT NOT NULL DEFAULT (''),
    MODIFY COLUMN last_run_date TEXT NOT NULL DEFAULT (''),
    MODIFY COLUMN owner TEXT NOT NULL DEFAULT ('');

ALTER TABLE mapping_row
    MODIFY COLUMN auto_id TEXT NOT NULL,
    MODIFY COLUMN tc_id TEXT NOT NULL;
