CREATE TABLE appointment (
    id VARCHAR(64) PRIMARY KEY,
    patient_id VARCHAR(64) NOT NULL,
    patient_dob DATE NOT NULL,
    visit_type VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE check_in_session (
    id VARCHAR(64) PRIMARY KEY,
    appointment_id VARCHAR(64) NOT NULL,
    patient_id VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    otp_code VARCHAR(16) NOT NULL,
    failed_otp_attempts INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_session_appointment FOREIGN KEY (appointment_id) REFERENCES appointment(id)
);

CREATE INDEX idx_session_appointment ON check_in_session(appointment_id);

CREATE TABLE check_in_task (
    id VARCHAR(64) PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    task_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    payload CLOB,
    CONSTRAINT fk_task_session FOREIGN KEY (session_id) REFERENCES check_in_session(id)
);

CREATE INDEX idx_task_session ON check_in_task(session_id);

CREATE TABLE audit_event (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_type VARCHAR(64) NOT NULL,
    session_id VARCHAR(64),
    appointment_id VARCHAR(64),
    detail VARCHAR(512),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);