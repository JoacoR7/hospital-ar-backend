ALTER TABLE bed ADD COLUMN eliminado boolean NOT NULL DEFAULT false;
ALTER TABLE patient ADD COLUMN eliminado boolean NOT NULL DEFAULT false;
ALTER TABLE bed_assignment ADD COLUMN eliminado boolean NOT NULL DEFAULT false;
ALTER TABLE user_account ADD COLUMN eliminado boolean NOT NULL DEFAULT false;
