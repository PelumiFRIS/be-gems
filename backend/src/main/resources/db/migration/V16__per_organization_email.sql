-- Mopelola's request: let the same email create/own more than one organisation.
-- Each organisation now gets its own account for that email instead of one
-- account being shared (and blocked) globally.
ALTER TABLE users DROP CONSTRAINT users_email_key;
ALTER TABLE users ADD CONSTRAINT users_organization_id_email_key UNIQUE (organization_id, email);
