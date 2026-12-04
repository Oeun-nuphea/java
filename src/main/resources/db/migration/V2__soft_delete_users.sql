-- Soft delete for users.

ALTER TABLE users ADD COLUMN deleted_at TIMESTAMP(6) WITH TIME ZONE;

-- Drop the old full unique constraint on email.
-- Its name differs per database (V1 named it uk_users_email; Hibernate-created tables use a generated name),
-- so find it by column instead of by name.
DO
$$
DECLARE
    r RECORD;
BEGIN
    FOR r IN
        SELECT con.conname
        FROM pg_constraint con
                 JOIN pg_class rel ON rel.oid = con.conrelid
                 JOIN pg_namespace nsp ON nsp.oid = rel.relnamespace
                 JOIN pg_attribute att ON att.attrelid = rel.oid AND att.attnum = ANY (con.conkey)
        WHERE nsp.nspname = current_schema()
          AND rel.relname = 'users'
          AND con.contype = 'u'
          AND att.attname = 'email'
          AND array_length(con.conkey, 1) = 1
        LOOP
            EXECUTE format('ALTER TABLE users DROP CONSTRAINT %I', r.conname);
        END LOOP;
END
$$;

-- Email must be unique only among active (non-deleted) users, so a deleted user's email can register again.
CREATE UNIQUE INDEX uk_users_email_active ON users (email) WHERE deleted_at IS NULL;

