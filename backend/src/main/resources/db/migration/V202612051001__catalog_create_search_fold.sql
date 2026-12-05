-- The text the admin search compares (CAT-29): lower case, accents removed, so "Giày Đá" and "giay da" meet.
-- One named function instead of the same expression repeated in every query.
--
-- unaccent() itself is only STABLE (its rules file could change), so an index on unaccent(name) is refused
-- (lesson G4.05 7.3). This wrapper is declared IMMUTABLE so that an index on catalog.search_fold(name) can be
-- added later if the list ever needs one. The price: after changing the unaccent rules, such an index must be
-- rebuilt by hand.
--
-- The SQL-standard body (RETURN …) is resolved when the function is created, and the dictionary is named in
-- full, so the function works whatever the caller's search_path.
CREATE FUNCTION catalog.search_fold(value TEXT) RETURNS TEXT
    LANGUAGE sql
    IMMUTABLE
    STRICT
    PARALLEL SAFE
RETURN public.unaccent('public.unaccent'::regdictionary, lower(value));
