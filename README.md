# Attendance — registro de asistencia con QR rotativo

El instructor proyecta un QR que cambia cada N segundos. El participante lo escanea, inicia sesión con su cuenta institucional (cualquier proveedor OIDC), toca "Registrar mi asistencia" y queda registrada. Al final, el instructor cierra la sesión y descarga el reporte.

Está hecho para la Universidad de Antioquia. El nombre de la institución, los dominios de correo, el proveedor de login y la base de datos van en configuración; los textos de la portada, en cambio, mencionan a la UdeA de forma fija.

> Estado: funcional de punta a punta, con pruebas unitarias, web y de integración.
>
> **Poner en producción:** ver [docs/DESPLIEGUE.md](docs/DESPLIEGUE.md) (servidor, PostgreSQL, HTTPS, proveedor de login, copias de seguridad).

## Pantallas

| Pantalla | Qué ofrece |
|----------|------------|
| Portada | Inicio de sesión y "Cómo funciona" en 3 pasos; con sesión iniciada, acceso a los cursos (instructor) o indicación para escanear (participante) |
| Mis cursos | Un curso por tarjeta e importación de inscritos por CSV, con tabla de ejemplo y resumen de filas importadas y omitidas |
| Proyección | QR, cuenta regresiva hasta el próximo código, contador de asistentes y botón para cerrar la sesión |
| Registro (celular) | Confirmación con la cuenta que se va a registrar, protegida contra el doble toque, y resultado |
| Reporte | Fecha de la sesión y descarga del reporte |
| Errores | Páginas 403, 404 y genérica con botón para volver |

Las vistas comparten el `<head>` y el encabezado (`templates/fragments/layout.html`), con un menú de usuario para cerrar sesión; la portada y la proyección no muestran ese encabezado. Los íconos son SVG en línea, compatibles con la CSP.

## Requisitos

- JDK 21 (un JRE no basta: hace falta `javac`)
- Maven 3.9+
- PostgreSQL (producción) — en desarrollo se usa H2 en memoria
- Docker con Compose (opcional): para levantar PostgreSQL local con `compose.yaml`

Si tienes varias versiones de Java, apunta Maven al JDK 21:

```bash
export JAVA_HOME=/ruta/al/jdk-21
mvn -v   # debe decir "Java version: 21"
```

## Ejecutar

```bash
cp .env.example .env          # completa los valores
mvn verify                    # compila, Checkstyle y pruebas (H2, sin Docker)
mvn verify -Pit               # además, la prueba de punta a punta sobre PostgreSQL (necesita Docker); antes de desplegar
mvn spring-boot:run -Pdev     # H2 + datos de prueba (el perfil Maven agrega H2 y activa el perfil dev)
```

En los perfiles `dev` y `postgres` la aplicación lee `.env` sola (`spring.config.import` en `application-dev.yml` y `application-postgres.yml`), sin exportar variables en la terminal. Sin perfil (producción) el `.env` no se carga. Ten en cuenta:

- Ejecuta los comandos **desde la raíz del proyecto**: la ruta del `.env` es relativa al directorio de ejecución y, si no lo encuentra, se ignora en silencio.
- No pongas comillas en los valores: `OIDC_CLIENT_ID="abc"` se leería con las comillas incluidas.
- Las variables de entorno reales tienen prioridad sobre el `.env`; en producción defínelas en el servidor y no uses el archivo.

Para probar el login en `dev` necesitas cuentas `@udea.edu.co`: ponlas en `DEV_INSTRUCTOR_EMAIL` y `DEV_PARTICIPANT_EMAIL` del `.env`. El instructor queda como dueño del curso `DEMO-101` y el participante queda inscrito en él.

### Perfiles

| Comando | Base de datos | Datos de prueba | Para qué |
|---------|---------------|-----------------|----------|
| `-Pdev` | H2 en memoria | Sí | Desarrollo diario, sin instalar nada |
| `-Pdev -Dspring-boot.run.profiles=dev,postgres` | PostgreSQL (`DB_URL`) | Sí | Comprobar que las migraciones son SQL portable |
| sin perfil | PostgreSQL (`DB_URL`) | No | Producción |

### PostgreSQL local con Docker

`compose.yaml` levanta PostgreSQL con el mismo `DB_USER` y `DB_PASSWORD` del `.env`:

```bash
docker compose up -d                                       # inicia PostgreSQL (127.0.0.1:5432)
mvn spring-boot:run -Pdev -Dspring-boot.run.profiles=dev,postgres
docker compose down                                        # detiene; con -v borra también los datos
```

A diferencia de H2, los datos persisten entre reinicios: Flyway no vuelve a aplicar las migraciones versionadas, y los datos de prueba (migración repetible) solo se recargan cuando Flyway detecta un cambio. Si cambias los correos del `.env` y no aparecen, empieza de cero con `docker compose down -v`.

## Configuración

Todo lo específico de una institución está en `src/main/resources/application.yml`:

| Propiedad | Para qué |
|-----------|----------|
| `attendance.institution-name` | Nombre que se muestra en las vistas |
| `attendance.allowed-email-domains` | Dominios de correo que pueden iniciar sesión |
| `attendance.instructor-emails` | Instructores iniciales (`INSTRUCTOR_EMAILS`, separados por comas): pueden importar su primer curso. Después, tener cursos a su nombre basta. El rol se calcula al iniciar sesión: un cambio aplica desde el siguiente login |
| `attendance.login.require-verified-email` | `true` por defecto: solo entran correos con `email_verified=true`. Ponerlo en `false` solo con un proveedor que no envía el claim y no deja editar el correo |
| `attendance.qr.window-seconds` | Cada cuántos segundos cambia el QR |
| `attendance.qr.tolerance-windows` | Ventanas anteriores aceptadas (latencia al escanear) |
| `attendance.qr.login-grace-seconds` | Plazo entre el escaneo y el toque en "Registrar mi asistencia" (incluye el login si hacía falta) |
| `attendance.qr.image-size` | Lado en píxeles de la imagen del QR |
| `attendance.session.token-key` | Clave maestra de la firma del QR (`ATTENDANCE_TOKEN_KEY`, mínimo 32 caracteres, **obligatoria**; el perfil `dev` trae una propia). La base solo guarda un aleatorio por sesión |
| `attendance.import.max-file-size` | Tamaño máximo del CSV de inscritos (por defecto `1MB`) |
| `attendance.session.max-duration-minutes` | Una sesión de asistencia abierta se considera cerrada pasado este tiempo, aunque el instructor olvide cerrarla |
| `attendance.time-zone` | Zona horaria de las horas que ve el usuario (reporte CSV y pantalla del participante); `ATTENDANCE_TIME_ZONE`. En la base todo se guarda en UTC |

Variables de entorno (ver `.env.example`): `DB_URL`, `DB_USER`, `DB_PASSWORD`, `OIDC_CLIENT_ID`, `OIDC_CLIENT_SECRET`, `OIDC_ISSUER_URI`, `ATTENDANCE_TOKEN_KEY` (obligatoria), `INSTRUCTOR_EMAILS` y, opcional, `ATTENDANCE_TIME_ZONE` (por defecto `America/Bogota`). Cualquier otra opción de `application.yml` se puede cambiar con su variable equivalente (p. ej. `ATTENDANCE_QR_WINDOWSECONDS`); la lista completa está en [docs/DESPLIEGUE.md](docs/DESPLIEGUE.md).

**Cambiar de proveedor de login** solo requiere cambiar `OIDC_ISSUER_URI` y las credenciales:

| Proveedor | `OIDC_ISSUER_URI` |
|-----------|-------------------|
| Google | `https://accounts.google.com` |
| Microsoft Entra ID | `https://login.microsoftonline.com/<tenant>/v2.0` |
| Keycloak | `https://<host>/realms/<realm>` |

La URL de redirección que debes registrar en el proveedor es `{baseUrl}/login/oauth2/code/oidc`.

## Arquitectura

Monolito modular (un solo `.jar`) con arquitectura hexagonal dentro de cada módulo. Spring Modulith (`ModularityTest`) y ArchUnit (`ArchitectureTest`) verifican los límites en cada build.

```
com.attendance
├── shared       kernel abierto: EmailAddress, EmailDomainPolicy, Institution, AttendanceProperties (solo lo transversal), Clock
├── identity     login OIDC, restricción por dominio, usuario actual
├── enrollment   participantes, cursos, inscripciones, importación CSV
├── session      abrir/cerrar sesión, token QR firmado (HMAC-SHA256)
├── attendance   registrar asistencia, contar asistentes
└── reporting    exportar reportes (CSV hoy, PDF/Excel mañana)
```

Dependencias entre módulos (siempre a través del paquete `api`):

```
attendance ──► session ──► enrollment ──► identity
     │                         ▲              ▲
     └─────────────────────────┘              │
reporting ────────────────────────────────────┘
```

`identity` no conoce a `enrollment`: define la interfaz `InstructorDirectory` en su `api` y `enrollment` la implementa.

### Capas de cada módulo

| Paquete | Contiene | Puede depender de |
|---------|----------|-------------------|
| `api/` | Casos de uso (interfaces) y DTOs (records) | `shared` |
| `domain/` | Entidades y reglas puras, sin Spring ni JPA | `shared.domain` |
| `application/` | Servicios que implementan los casos de uso; `port/out/` | `api`, `domain`, `shared.domain`, `api` de otros módulos (nunca clases de configuración de Spring) |
| `infrastructure/` | Adaptadores: `web/`, `persistence/`, `security/`, `config/` (su `@ConfigurationProperties` y los valores de dominio que reciben los servicios, p. ej. `SessionPolicy`) | Todo lo anterior del mismo módulo |

### Token del QR

```
token     = sessionId.window.signature
window    = epochSeconds(clock) / windowSeconds
sessionKey = HMAC-SHA256(tokenKey, "attendance-qr-session-key:" + sessionSecret)
signature  = Base64Url(HMAC-SHA256(sessionKey, sessionId + "." + window))
```

Es válido si `window` es la actual o está hasta `toleranceWindows` atrás. La firma se compara en tiempo constante. El secreto nunca sale del servidor, y `tokenKey` (`ATTENDANCE_TOKEN_KEY`) ni siquiera está en la base: una copia de la base no basta para firmar. La rotación no usa hilos: el servidor calcula el token del momento y el navegador recarga la imagen con `setInterval`.

### Base de datos

Cada módulo es dueño de sus tablas; ninguno escribe en las de otro. Migraciones Flyway en SQL estándar (corren en PostgreSQL y H2).

| Módulo | Tablas |
|--------|--------|
| enrollment | `participants`, `courses`, `enrollments` |
| session | `sessions` |
| attendance | `attendance_records` (PK `(session_id, participant_id)`) |
| reporting | solo lectura de las vistas `report_sessions` y `attendance_report` |

Un doble clic en "Iniciar sesión de asistencia" no abre dos sesiones: `sessions.open_course_id` (igual a `course_id` mientras la sesión está abierta, `NULL` al cerrarla) tiene una restricción `UNIQUE`, y la petición que pierde responde con la sesión de la otra. `session` no bloquea ni lee tablas de otros módulos.

## Cómo agregar un módulo

1. Crea `com.attendance.<modulo>` con `package-info.java` anotado con `@ApplicationModule`.
2. Crea las capas `api/` (con `package-info.java` anotado con `@NamedInterface("api")`), `domain/`, `application/port/out/` e `infrastructure/`.
3. Usa otros módulos solo a través de su `api`. Si un módulo existente necesita algo del nuevo, define la interfaz en el `api` del existente y que el nuevo la implemente (como `InstructorDirectory`).
4. Agrega sus tablas con una nueva migración `V<n>__<modulo>.sql`. Si necesita parámetros, crea su propio `@ConfigurationProperties` en `infrastructure/config/` (no edites `AttendanceProperties`).
5. Corre `mvn verify`: `ModularityTest` falla si rompiste algún límite.

Extensiones típicas (sin tocar servicios ni plantillas):
- **Nuevo formato de reporte:** agrega un valor al enum `ReportFormat` (nombre, tipo de contenido y extensión) y una clase `implements ReportExporter`. El servicio elige el exportador y la página lista los formatos del enum, así que no cambian.
- **Nueva fuente de inscritos:** una clase `implements EnrollmentSource`. Hoy el formulario solo sube CSV (`CourseController` pide la fuente `"csv"`); ofrecer otra fuente en la pantalla exige agregar ese selector.
- **Otro proveedor de login:** solo YAML.

## Reglas del código

Checkstyle hace fallar el build si se incumplen: sin números mágicos, métodos de ≤ 25 líneas, sin `if` anidados profundos, sin imports con `*`, sin `catch` vacíos ni `catch (Exception)`, sin `while (true)` / `for (;;)`, sin `X.now()` (usa el `Clock` inyectado) y sin `@Autowired` (inyección por constructor).

Además: DTOs y objetos de valor como `record`; nunca devolver `null` (usa `Optional`); resultados de negocio con `sealed interface`; código en inglés y documentación en español, sin comentarios en el código: las explicaciones van en este README y en `docs/`.
