CREATE UNIQUE INDEX uq_person_name_lower ON person (lower(name));
CREATE UNIQUE INDEX uq_genre_name_lower ON genre (lower(name));
