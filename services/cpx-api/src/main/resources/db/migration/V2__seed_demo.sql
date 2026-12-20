INSERT INTO appointment (id, patient_id, patient_dob, visit_type, status)
VALUES ('apt-demo-1', 'P-1001', DATE '1990-01-15', 'OFFICE_FOLLOW_UP', 'CONFIRMED');

INSERT INTO appointment (id, patient_id, patient_dob, visit_type, status)
VALUES ('apt-ineligible-1', 'P-1002', DATE '1985-06-01', 'PROCEDURE_ONLY', 'CONFIRMED');