-- Search that ignores Vietnamese accents: "giay" finds "Giày" (CAT-29, architecture.md 2). A trusted
-- extension since PostgreSQL 13, so the database owner can create it without being a superuser.
--
-- Installed in `public` and always called with the dictionary named in full,
-- public.unaccent('public.unaccent', x): the one-argument form looks the dictionary up through search_path
-- and fails in a session whose search_path does not contain `public`.
CREATE EXTENSION IF NOT EXISTS unaccent WITH SCHEMA public;
