CREATE TABLE spring_session (
    primary_id char(36) PRIMARY KEY,
    session_id char(36) NOT NULL UNIQUE,
    creation_time bigint NOT NULL,
    last_access_time bigint NOT NULL,
    max_inactive_interval integer NOT NULL,
    expiry_time bigint NOT NULL,
    principal_name varchar(255)
);
CREATE INDEX session_expiry ON spring_session(expiry_time);
CREATE INDEX session_principal ON spring_session(principal_name);
CREATE TABLE spring_session_attributes (
    session_primary_id char(36) REFERENCES spring_session(primary_id) ON DELETE CASCADE,
    attribute_name varchar(200) NOT NULL,
    attribute_bytes bytea NOT NULL,
    PRIMARY KEY (session_primary_id, attribute_name)
);
CREATE INDEX IF NOT EXISTS attendance_by_day ON attendance(held_on, session_id);
CREATE INDEX IF NOT EXISTS attendance_by_student ON attendance(student_id, status, session_id);
CREATE INDEX IF NOT EXISTS room_calendar ON room_bookings(day, start_hour);
CREATE INDEX IF NOT EXISTS enrollment_by_course ON inscriptions(cours_id, etudiant_id);
CREATE INDEX IF NOT EXISTS course_teacher ON cours(prof_id);
CREATE INDEX IF NOT EXISTS timetable_course ON emploi_du_temps(cours_id);
CREATE INDEX IF NOT EXISTS account_email ON users(upper(email));
