INSERT INTO workbook (name) VALUES ('food-nux-login.xlsx');

INSERT INTO manual_tc (workbook_id, tc_id, module, title, automation_decision, priority)
SELECT id, 'FD-SAMPLE-1', 'Food | Feature | Login', 'Sample login case', 'Automate', 'High'
FROM workbook WHERE name = 'food-nux-login.xlsx';