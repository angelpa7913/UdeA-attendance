-- Propósito: índice de enrollments por curso (módulo enrollment).
--
-- La PK (participant_id, course_id) solo sirve para buscar por participante. El reporte
-- (JOIN enrollments ON course_id) y la importación (findByCourseIdIn) buscan por curso.

CREATE INDEX idx_enrollments_course_id ON enrollments (course_id);
