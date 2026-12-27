-- Retain the IDs referenced by existing bookings and inventories.
UPDATE study_rooms r SET name = 'F' || r.id, location = 'Bloc F'
FROM (VALUES (1,'Atelier Atlas'), (2,'Studio Ocre'), (3,'Espace Oasis'),
             (4,'Lab Horizon'), (5,'Salon Jasmin'), (6,'Forum Argane')) AS demo(id,name)
WHERE r.id = demo.id AND r.name = demo.name
  AND NOT EXISTS (SELECT 1 FROM study_rooms WHERE name = 'F' || r.id);

-- Capacities are illustrative. Offices are listed only in administration.
WITH campus(name, location, capacity, bookable) AS (
    SELECT 'F' || n, 'Bloc F', 30, true FROM generate_series(1,12) n
    UNION ALL VALUES
      ('A','Génie électrique et industriel',30,true),
      ('B','Cybersécurité',30,true),
      ('C','Mathématiques et informatique',30,true),
      ('D','Bloc D',30,true),
      ('E','Génie des procédés',30,true),
      ('T','Génie des procédés',30,true),
      ('Amphi 1','Amphithéâtres',120,true),
      ('Amphi 2','Amphithéâtres',120,true),
      ('Amphithéâtre','Amphithéâtres',200,true),
      ('Bibliothèque','Bibliothèque',40,true),
      ('Bureau du directeur','Administration',1,false),
      ('Bureau du directeur adjoint','Administration',1,false)
    UNION ALL
    SELECT 'Bureau du responsable de l’année ' || n, 'Administration', 1, false
    FROM generate_series(1,5) n
)
INSERT INTO study_rooms(id,name,location,capacity,equipment,bookable)
SELECT (SELECT coalesce(max(id),0) FROM study_rooms) + row_number() OVER (ORDER BY length(name),name),
       name,location,capacity,'',bookable
FROM campus c WHERE NOT EXISTS (SELECT 1 FROM study_rooms r WHERE lower(r.name)=lower(c.name));

UPDATE emploi_du_temps SET salle = CASE salle
    WHEN 'Amphi A' THEN 'Amphi 1' WHEN 'Amphi B' THEN 'Amphi 2'
    WHEN 'TP-3' THEN 'F3' WHEN 'TP-1' THEN 'F1' WHEN 'Salle B12' THEN 'F12' END
WHERE salle IN ('Amphi A','Amphi B','TP-3','TP-1','Salle B12')
  AND cours_id IN (SELECT id FROM cours WHERE code IN ('GL301','PW301','BDA301','RA301'));
UPDATE examens SET salle = CASE salle
    WHEN 'Amphi A' THEN 'Amphi 1' WHEN 'Amphi B' THEN 'Amphi 2'
    WHEN 'Amphi C' THEN 'Amphithéâtre' WHEN 'Salle TP' THEN 'F1' END
WHERE salle IN ('Amphi A','Amphi B','Amphi C','Salle TP')
  AND cours_id IN (SELECT id FROM cours WHERE code IN ('GL301','PW301','BDA301','RA301'));
UPDATE reunions SET salle='F1' WHERE salle='TP-1' AND titre='Soutien TP';

INSERT INTO programs(name) VALUES ('Génie électrique'), ('Génie industriel'), ('Cybersécurité'),
    ('Génie informatique'), ('Management et gouvernance des systèmes d’information'),
    ('Génie des procédés et énergies renouvelables') ON CONFLICT (name) DO NOTHING;
