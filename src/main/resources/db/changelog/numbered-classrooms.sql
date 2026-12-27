-- Preserve existing booking and inventory references when expanding the demo blocks.
CREATE TEMP TABLE campus_classrooms ON COMMIT DROP AS
SELECT block, location, unnest(names) AS name
FROM (VALUES
    ('A', 'Génie électrique et industriel', ARRAY['A1','A2','A3']),
    ('B', 'Cybersécurité', ARRAY['B1','B2','B3']),
    ('C', 'Mathématiques et informatique', ARRAY['C01','C02','Info1','Info2']),
    ('D', 'Bloc D', ARRAY['D1','D2','D3']),
    ('E', 'Génie des procédés', ARRAY['E1','E2','E3'])
) AS blocks(block, location, names);

CREATE TEMP TABLE campus_renames ON COMMIT DROP AS
SELECT r.id, r.name AS old_name, c.name
FROM study_rooms r JOIN campus_classrooms c ON r.name=c.block AND r.location=c.location
WHERE c.name IN ('A1','B1','C01','D1','E1')
  AND NOT EXISTS (SELECT 1 FROM study_rooms x WHERE lower(x.name)=lower(c.name));

UPDATE study_rooms r SET name=m.name FROM campus_renames m WHERE r.id=m.id;
UPDATE emploi_du_temps t SET salle=m.name FROM campus_renames m WHERE t.salle=m.old_name;
UPDATE examens e SET salle=m.name FROM campus_renames m WHERE e.salle=m.old_name;
UPDATE reunions r SET salle=m.name FROM campus_renames m WHERE r.salle=m.old_name;

INSERT INTO study_rooms(id, name, location, capacity, equipment, bookable)
SELECT (SELECT coalesce(max(id),0) FROM study_rooms) + row_number() OVER (ORDER BY block,name),
       name, location, 30, '', true
FROM campus_classrooms c
WHERE NOT EXISTS (SELECT 1 FROM study_rooms r WHERE lower(r.name)=lower(c.name));
