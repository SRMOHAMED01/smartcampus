-- Initialisation complète de la base de données SmartCampus
-- Rôles: ETUDIANT, PROFESSEUR, ADMINISTRATEUR

CREATE TABLE IF NOT EXISTS users (
    id SERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('ETUDIANT','PROFESSEUR','ADMINISTRATEUR')),
    nom VARCHAR(100),
    prenom VARCHAR(100),
    filiere VARCHAR(100),
    groupe VARCHAR(50)
);

-- Upgrade an existing database created before the role and profile columns were added.
ALTER TABLE users ADD COLUMN IF NOT EXISTS role VARCHAR(20);
ALTER TABLE users ADD COLUMN IF NOT EXISTS nom VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS prenom VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS filiere VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS groupe VARCHAR(50);

-- Cours
CREATE TABLE IF NOT EXISTS cours (
    id SERIAL PRIMARY KEY,
    intitule VARCHAR(150) NOT NULL,
    code VARCHAR(20) UNIQUE NOT NULL,
    filiere VARCHAR(100) NOT NULL,
    semestre VARCHAR(10) NOT NULL,
    prof_id INTEGER REFERENCES users(id) ON DELETE SET NULL
);

-- Emploi du temps
CREATE TABLE IF NOT EXISTS emploi_du_temps (
    id SERIAL PRIMARY KEY,
    cours_id INTEGER REFERENCES cours(id) ON DELETE CASCADE,
    jour VARCHAR(10) NOT NULL CHECK (jour IN ('LUNDI','MARDI','MERCREDI','JEUDI','VENDREDI','SAMEDI')),
    heure_debut TIME NOT NULL,
    heure_fin TIME NOT NULL,
    salle VARCHAR(50),
    type_seance VARCHAR(10) CHECK (type_seance IN ('COURS','TD','TP'))
);

-- Examens
CREATE TABLE IF NOT EXISTS examens (
    id SERIAL PRIMARY KEY,
    cours_id INTEGER REFERENCES cours(id) ON DELETE CASCADE,
    filiere VARCHAR(100) NOT NULL,
    groupe VARCHAR(50),
    date_examen DATE NOT NULL,
    heure_debut TIME NOT NULL,
    heure_fin TIME NOT NULL,
    salle VARCHAR(50),
    type_examen VARCHAR(15) CHECK (type_examen IN ('PARTIEL','CONTROLE','EXAMEN_FINAL'))
);

-- Notes
CREATE TABLE IF NOT EXISTS notes (
    id SERIAL PRIMARY KEY,
    etudiant_id INTEGER REFERENCES users(id) ON DELETE CASCADE,
    cours_id INTEGER REFERENCES cours(id) ON DELETE CASCADE,
    note_cc NUMERIC(4,2),
    note_tp NUMERIC(4,2),
    note_examen NUMERIC(4,2),
    note_finale NUMERIC(4,2),
    UNIQUE(etudiant_id, cours_id)
);

-- Réunions / Rendez-vous
CREATE TABLE IF NOT EXISTS reunions (
    id SERIAL PRIMARY KEY,
    prof_id INTEGER REFERENCES users(id) ON DELETE CASCADE,
    titre VARCHAR(150) NOT NULL,
    description TEXT,
    date_reunion DATE NOT NULL,
    heure_debut TIME NOT NULL,
    heure_fin TIME NOT NULL,
    salle VARCHAR(50),
    participants VARCHAR(255)
);

-- Annonces
CREATE TABLE IF NOT EXISTS annonces (
    id SERIAL PRIMARY KEY,
    auteur_id INTEGER REFERENCES users(id) ON DELETE SET NULL,
    titre VARCHAR(150) NOT NULL,
    contenu TEXT NOT NULL,
    cible VARCHAR(20) CHECK (cible IN ('TOUS','ETUDIANT','PROFESSEUR','ADMINISTRATEUR')),
    date_creation TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Inscriptions (étudiants dans cours)
CREATE TABLE IF NOT EXISTS inscriptions (
    id SERIAL PRIMARY KEY,
    etudiant_id INTEGER REFERENCES users(id) ON DELETE CASCADE,
    cours_id INTEGER REFERENCES cours(id) ON DELETE CASCADE,
    UNIQUE(etudiant_id, cours_id)
);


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
