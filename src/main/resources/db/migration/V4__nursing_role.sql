ALTER TABLE user_role DROP CONSTRAINT IF EXISTS user_role_role_check;
ALTER TABLE user_role ADD CONSTRAINT user_role_role_check CHECK (role IN ('ROOT', 'MEDICO', 'ENFERMERO'));
ALTER TABLE clinical_history_entry ADD COLUMN entry_type varchar(20) NOT NULL DEFAULT 'MEDICAL'
    CONSTRAINT clinical_history_entry_type_check CHECK (entry_type IN ('MEDICAL', 'NURSING'));
