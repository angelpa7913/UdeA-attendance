-- Propósito: vista de solo lectura con los datos de cabecera de cada sesión (curso y fecha), para que
-- el módulo reporting pueda mostrar la página del reporte y autorizar la descarga aunque nadie haya
-- registrado asistencia (attendance_report solo tiene filas cuando hay registros).
-- Igual que attendance_report, es un punto de cruce entre módulos solo para leer, y no expone el secreto.

CREATE VIEW report_sessions AS
SELECT s.id AS session_id,
       s.opened_at AS session_opened_at,
       s.instructor_email,
       c.code AS course_code,
       c.group_code AS course_group,
       c.name AS course_name
FROM sessions s
JOIN courses c ON c.id = s.course_id;
