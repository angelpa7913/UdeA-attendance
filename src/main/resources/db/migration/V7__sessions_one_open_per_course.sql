-- Propósito: una sola sesión abierta por curso, garantizada por la base (módulo session).
--
-- open_course_id vale course_id mientras la sesión está abierta y NULL al cerrarla (lo calcula
-- SessionJpaEntity). Una restricción UNIQUE admite varios NULL en PostgreSQL y en H2, así que solo
-- limita las sesiones abiertas. Reemplaza el SELECT ... FOR UPDATE sobre courses (tabla de enrollment):
-- session ya no bloquea filas de otro módulo.

ALTER TABLE sessions ADD COLUMN open_course_id BIGINT;

UPDATE sessions SET open_course_id = course_id WHERE closed_at IS NULL;

ALTER TABLE sessions ADD CONSTRAINT uq_sessions_open_course UNIQUE (open_course_id);
