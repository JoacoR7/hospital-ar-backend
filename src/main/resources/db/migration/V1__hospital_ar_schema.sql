CREATE TABLE user_account (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    external_subject varchar(160) NOT NULL UNIQUE,
    username varchar(120) NOT NULL UNIQUE,
    display_name varchar(160) NOT NULL,
    enabled boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE TABLE user_role (
    user_id uuid NOT NULL REFERENCES user_account(id),
    role varchar(30) NOT NULL CHECK (role IN ('ROOT', 'MEDICO')),
    PRIMARY KEY (user_id, role)
);

CREATE TABLE bed (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    visible_code varchar(40) NOT NULL UNIQUE,
    sector varchar(80) NOT NULL,
    room varchar(80) NOT NULL,
    status varchar(30) NOT NULL CHECK (status IN ('AVAILABLE','OCCUPIED','OUT_OF_SERVICE','DISABLED')),
    qr_public_id varchar(64) NOT NULL UNIQUE,
    qr_version integer NOT NULL DEFAULT 1,
    qr_rotated_at timestamptz NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE TABLE patient (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    fictional_document varchar(40) NOT NULL UNIQUE,
    given_name varchar(100) NOT NULL,
    family_name varchar(100) NOT NULL,
    birth_date date NOT NULL,
    sex varchar(30) NOT NULL,
    active boolean NOT NULL DEFAULT true,
    admission_reason varchar(2000) NOT NULL,
    base_conditions jsonb NOT NULL DEFAULT '[]',
    vital_signs jsonb NOT NULL DEFAULT '{}',
    daily_evolution jsonb NOT NULL DEFAULT '[]',
    current_treatment jsonb NOT NULL DEFAULT '[]',
    indications jsonb NOT NULL DEFAULT '[]',
    positive_studies jsonb NOT NULL DEFAULT '[]',
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);

CREATE TABLE bed_assignment (
    id uuid PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    bed_id uuid NOT NULL REFERENCES bed(id),
    patient_id uuid NOT NULL REFERENCES patient(id),
    started_at timestamptz NOT NULL,
    ended_at timestamptz,
    assigned_by uuid NOT NULL REFERENCES user_account(id),
    ended_by uuid REFERENCES user_account(id),
    end_reason varchar(500),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CHECK (ended_at IS NULL OR ended_at >= started_at)
);

CREATE UNIQUE INDEX uq_active_assignment_bed ON bed_assignment (bed_id) WHERE ended_at IS NULL;
CREATE UNIQUE INDEX uq_active_assignment_patient ON bed_assignment (patient_id) WHERE ended_at IS NULL;

CREATE TABLE audit_event (
    id uuid PRIMARY KEY,
    occurred_at timestamptz NOT NULL,
    actor_subject varchar(160) NOT NULL,
    actor_username varchar(120) NOT NULL,
    action varchar(80) NOT NULL,
    entity_type varchar(80) NOT NULL,
    entity_id uuid,
    outcome varchar(30) NOT NULL,
    correlation_id uuid NOT NULL,
    changes_redacted jsonb NOT NULL DEFAULT '{}'
);

CREATE OR REPLACE FUNCTION deny_audit_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'audit_event is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER audit_event_no_update BEFORE UPDATE OR DELETE ON audit_event
FOR EACH ROW EXECUTE FUNCTION deny_audit_mutation();
