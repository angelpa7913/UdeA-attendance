-- Propósito: el reporte lista a TODOS los inscritos del curso de la sesión, no solo a quienes asistieron.
-- Los ausentes quedan con registered_at NULL. Reemplaza la vista de V4 (que partía de attendance_records);
-- V4 no se edita porque Flyway valida el checksum de las migraciones ya aplicadas.
-- Nota: quien se inscribió en el curso después de la sesión también aparece, como ausente.
-- Sigue siendo solo lectura y no expone el secreto de la sesión.

DROP VIEW attendance_report;

CREATE VIEW attendance_report AS
SELECT s.id AS session_id,
       s.opened_at AS session_opened_at,
       s.instructor_email,
       c.code AS course_code,
       c.group_code AS course_group,
       c.name AS course_name,
       p.email AS participant_email,
       p.full_name AS participant_name,
       p.external_id,
       a.registered_at
FROM sessions s
JOIN courses c ON c.id = s.course_id
JOIN enrollments e ON e.course_id = s.course_id
JOIN participants p ON p.id = e.participant_id
LEFT JOIN attendance_records a ON a.session_id = s.id AND a.participant_id = p.id;
