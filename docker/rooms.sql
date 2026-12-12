BEGIN;
CREATE TABLE IF NOT EXISTS study_rooms (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL,
    location TEXT NOT NULL,
    capacity INTEGER NOT NULL CHECK (capacity > 0),
    equipment TEXT NOT NULL
);

INSERT INTO study_rooms VALUES
    (1, 'Atelier Atlas', 'Bibliothèque · Étage 1', 8, 'Tableau blanc'),
    (2, 'Studio Ocre', 'Bloc B · Étage 2', 4, 'Écran'),
    (3, 'Espace Oasis', 'Bibliothèque · RDC', 6, 'Écran'),
    (4, 'Lab Horizon', 'Bloc C · Étage 1', 12, 'Projecteur'),
    (5, 'Salon Jasmin', 'Bloc B · RDC', 4, 'Tableau blanc'),
    (6, 'Forum Argane', 'Bloc C · Étage 2', 10, 'Projecteur')
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS room_bookings (
    id SERIAL PRIMARY KEY,
    room_id INTEGER NOT NULL REFERENCES study_rooms(id),
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    day DATE NOT NULL,
    start_hour INTEGER NOT NULL CHECK (start_hour BETWEEN 8 AND 17),
    UNIQUE (room_id, day, start_hour),
    UNIQUE (user_id, day, start_hour)
);
ALTER TABLE emploi_du_temps ADD COLUMN IF NOT EXISTS groupe varchar(50);
CREATE TABLE IF NOT EXISTS attendance (
    session_id integer REFERENCES emploi_du_temps ON DELETE CASCADE,
    student_id integer REFERENCES users ON DELETE CASCADE,
    held_on date NOT NULL,
    status text NOT NULL CHECK(status IN ('Présent','Absent','Justifié')),
    PRIMARY KEY(session_id, student_id, held_on)
);
COMMIT;
