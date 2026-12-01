CREATE TABLE patient_document (
    id uuid PRIMARY KEY, version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL, updated_at timestamptz NOT NULL, eliminado boolean NOT NULL DEFAULT false,
    patient_id uuid NOT NULL REFERENCES patient(id),
    file_name varchar(180) NOT NULL, media_type varchar(100) NOT NULL, size_bytes bigint NOT NULL,
    category varchar(30) NOT NULL, description varchar(1000) NOT NULL,
    uploaded_by uuid NOT NULL, uploaded_by_name varchar(160) NOT NULL, content bytea NOT NULL,
    CONSTRAINT patient_document_size CHECK(size_bytes>0 AND size_bytes<=10485760)
);
CREATE INDEX idx_document_patient ON patient_document(patient_id,created_at DESC) WHERE eliminado=false;
CREATE TABLE clinical_history_entry (
    id uuid PRIMARY KEY, version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL, updated_at timestamptz NOT NULL, eliminado boolean NOT NULL DEFAULT false,
    patient_id uuid NOT NULL REFERENCES patient(id), title varchar(160) NOT NULL, body text NOT NULL,
    occurred_at timestamptz NOT NULL, author_id uuid NOT NULL, author_name varchar(160) NOT NULL
);
CREATE INDEX idx_history_patient ON clinical_history_entry(patient_id,occurred_at DESC) WHERE eliminado=false;
