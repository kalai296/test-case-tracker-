-- Imported workbooks may contain duplicate IDs and long cell values; mirror .xlsx semantics.
ALTER TABLE manual_tc DROP CONSTRAINT IF EXISTS manual_tc_workbook_id_tc_id_key;
ALTER TABLE automated_test DROP CONSTRAINT IF EXISTS automated_test_workbook_id_auto_id_key;
ALTER TABLE mapping_row DROP CONSTRAINT IF EXISTS mapping_row_workbook_id_auto_id_tc_id_key;

ALTER TABLE manual_tc
    ALTER COLUMN tc_id TYPE TEXT,
    ALTER COLUMN priority TYPE TEXT,
    ALTER COLUMN type TYPE TEXT,
    ALTER COLUMN owner TYPE TEXT;

ALTER TABLE automated_test
    ALTER COLUMN auto_id TYPE TEXT,
    ALTER COLUMN framework TYPE TEXT,
    ALTER COLUMN suite_tag TYPE TEXT,
    ALTER COLUMN test_level TYPE TEXT,
    ALTER COLUMN last_result TYPE TEXT,
    ALTER COLUMN last_run_date TYPE TEXT,
    ALTER COLUMN owner TYPE TEXT;

ALTER TABLE mapping_row
    ALTER COLUMN auto_id TYPE TEXT,
    ALTER COLUMN tc_id TYPE TEXT;
