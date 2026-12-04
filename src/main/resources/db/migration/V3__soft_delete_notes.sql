-- Soft delete for notes.
-- Note.java: @SQLDelete sets deleted_at, @SQLRestriction("deleted_at IS NULL") hides deleted notes.

ALTER TABLE notes ADD COLUMN deleted_at TIMESTAMP(6) WITH TIME ZONE;

