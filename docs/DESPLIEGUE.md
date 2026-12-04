# Guía de despliegue en producción

Cómo poner la aplicación en un servidor propio, con dominio, HTTPS, PostgreSQL y el login de la institución.
Los ejemplos usan Ubuntu Server 24.04 LTS, pero sirven para cualquier Linux con systemd.

Al terminar tendrás esto:

```
Celulares y PC ──HTTPS──► Caddy o Nginx (puertos 80/443, certificado TLS)
                               │  reenvía a 127.0.0.1:8080
                               ▼
                         Aplicación (Java 21, servicio systemd)
                               │
                               ▼
                         PostgreSQL (solo local)
```

El proxy atiende HTTPS y reenvía a la aplicación, que solo escucha dentro del servidor. El login lo hace el
proveedor OIDC de la institución; la aplicación nunca ve contraseñas.

---

## 0. Antes de empezar

| Necesitas | Detalle |
|-----------|---------|
| Servidor Linux | 2 GB de RAM y 1 vCPU bastan para empezar. Acceso con `sudo` |
| Dominio | Un nombre que apunte a la IP pública del servidor (registro DNS tipo A), por ejemplo `asistencia.ejemplo.edu.co` |
| Puertos abiertos | 80 y 443 desde internet (el 80 lo usa el certificado TLS) |
| Java 21 | Para ejecutar basta el JRE |
| PostgreSQL | Versión 15 o superior (verificado con 17) |
| Proveedor OIDC | Acceso para registrar una aplicación en el proveedor de las cuentas institucionales |

Averigua con el área de TI **qué proveedor gestiona las cuentas institucionales** (Google Workspace, Microsoft
Entra ID, Keycloak u otro). La aplicación funciona con cualquiera que hable OpenID Connect; solo cambian tres
valores de configuración.

En esta guía, reemplaza siempre `asistencia.ejemplo.edu.co` por tu dominio real.

---

## 1. Registrar la aplicación en el proveedor de login

En cualquier proveedor necesitas:

- **Tipo de aplicación:** web (con *client secret*).
- **URI de redirección:** `https://asistencia.ejemplo.edu.co/login/oauth2/code/oidc` (exacta: `https`, sin barra final).
- **Scopes:** `openid`, `profile` y `email`.
- **Al terminar, anota:** el *issuer URI*, el *client ID* y el *client secret*.

> **Importante:** el token de identidad debe incluir el claim `email`. Si no viene, la aplicación rechaza el
> login con el mensaje "Tu cuenta no tiene un correo válido asociado".

### Google Workspace

1. En [Google Cloud Console](https://console.cloud.google.com), crea el proyecto **dentro de la organización
   de la institución** (pídele a TI que te dé acceso).
2. *Google Auth Platform → Audience*: elige **Internal**. Así solo entran cuentas de la institución, no hacen
   falta usuarios de prueba y Google no exige verificación.
3. *Clients → Create client → Web application*, con la URI de redirección de arriba.
4. Issuer URI: `https://accounts.google.com`.

Si el proyecto no pertenece a la organización, solo podrás elegir **External**. En ese caso, pasa la app de
*Testing* a *In production*; si no, solo entrarán los usuarios de prueba. La restricción por dominio la sigue
haciendo la aplicación con `ATTENDANCE_ALLOWEDEMAILDOMAINS`.

### Microsoft Entra ID (Office 365)

1. *Entra ID → App registrations → New registration*. Plataforma **Web**, con la URI de redirección de arriba.
2. *Certificates & secrets → New client secret*. Anota el valor (solo se muestra una vez) y su fecha de vencimiento.
3. *Token configuration → Add optional claim → ID → email*. Sin esto, el token puede llegar sin correo.
4. Issuer URI: `https://login.microsoftonline.com/<tenant-id>/v2.0` (el *tenant ID* está en *Overview*).

### Keycloak

1. En el *realm* de la institución, crea un cliente OpenID Connect con *Client authentication* activado.
2. *Valid redirect URIs*: la URI de redirección de arriba.
3. Issuer URI: `https://<host-de-keycloak>/realms/<realm>`.

---

## 2. Preparar el servidor

```bash
sudo apt update
sudo apt install -y openjdk-21-jre-headless postgresql
java -version          # debe decir 21
```

Crea un usuario de sistema sin acceso interactivo, para que la aplicación no corra como `root`:

```bash
sudo useradd --system --home-dir /opt/attendance --shell /usr/sbin/nologin attendance
sudo mkdir -p /opt/attendance /etc/attendance
```

---

## 3. Crear la base de datos

Genera una contraseña y guárdala; la usarás en el paso 5:

```bash
openssl rand -base64 24
```

```bash
sudo -u postgres psql
```

```sql
CREATE ROLE attendance LOGIN PASSWORD 'pega-aqui-la-contraseña';
CREATE DATABASE attendance OWNER attendance;
\q
```

No crees tablas a mano: **Flyway crea y actualiza el esquema solo** cada vez que arranca la aplicación.
`OWNER attendance` es necesario para que Flyway pueda crear las tablas.

PostgreSQL escucha por defecto solo en `localhost`. Déjalo así.

---

## 4. Compilar e instalar la aplicación

En tu computador de desarrollo (con JDK 21 y Maven):

```bash
mvn clean verify       # compila, Checkstyle y todas las pruebas
```

Esto genera `target/attendance-0.1.0-SNAPSHOT.jar`. Cópialo al servidor:

```bash
scp target/attendance-0.1.0-SNAPSHOT.jar usuario@servidor:/tmp/attendance.jar
```

En el servidor:

```bash
sudo install -o root -g attendance -m 644 /tmp/attendance.jar /opt/attendance/attendance.jar
```

---

## 5. Configuración (variables de entorno)

En producción **no se usa `.env` ni el perfil `dev`**. Toda la configuración va en un archivo que solo lee
systemd. Crea `/etc/attendance/attendance.env`:

```bash
sudo nano /etc/attendance/attendance.env
```

```ini
# --- Base de datos ---
DB_URL=jdbc:postgresql://localhost:5432/attendance
DB_USER=attendance
DB_PASSWORD=pega-aqui-la-contraseña

# --- Login (paso 1) ---
OIDC_ISSUER_URI=https://accounts.google.com
OIDC_CLIENT_ID=pega-aqui-el-client-id
OIDC_CLIENT_SECRET=pega-aqui-el-client-secret

# --- Firma del QR ---
# Clave maestra (mínimo 32 caracteres). Genérala con: openssl rand -base64 32
ATTENDANCE_TOKEN_KEY=pega-aqui-la-clave-generada

# --- Institución ---
ATTENDANCE_INSTITUTIONNAME="Universidad de Antioquia"
ATTENDANCE_ALLOWEDEMAILDOMAINS=udea.edu.co
# Instructores que pueden importar su primer curso (separados por comas). Después basta con tener cursos.
INSTRUCTOR_EMAILS=profe1@udea.edu.co,profe2@udea.edu.co

# --- Detrás del proxy HTTPS ---
SERVER_ADDRESS=127.0.0.1
SERVER_PORT=8080
SERVER_FORWARDHEADERSSTRATEGY=native

# --- Zona horaria ---
# Horas del reporte CSV y de la pantalla del participante (por defecto America/Bogota).
ATTENDANCE_TIME_ZONE=America/Bogota
# Zona del proceso: solo afecta la hora de los logs.
TZ=America/Bogota
```

Protege el archivo: contiene secretos.

```bash
sudo chown root:attendance /etc/attendance/attendance.env
sudo chmod 640 /etc/attendance/attendance.env
```

### Qué hace cada grupo

| Variable | Para qué |
|----------|----------|
| `DB_*` | Conexión a PostgreSQL |
| `OIDC_*` | Proveedor de login. Cambiar de proveedor es cambiar solo estas tres |
| `ATTENDANCE_TOKEN_KEY` | Clave maestra de la firma del QR. **Obligatoria**: sin ella la aplicación no arranca. La base solo guarda un aleatorio por sesión, así que una copia de la base no basta para fabricar QR. Si la cambias, los QR proyectados en ese momento dejan de servir hasta que la pantalla muestre el siguiente |
| `ATTENDANCE_INSTITUTIONNAME` | Nombre que se muestra en todas las páginas |
| `ATTENDANCE_ALLOWEDEMAILDOMAINS` | Dominios que pueden entrar, separados por comas. Cualquier otro correo es rechazado |
| `INSTRUCTOR_EMAILS` | Instructores iniciales. **Quien esté aquí puede crear cursos**: mantenla corta |
| `SERVER_ADDRESS=127.0.0.1` | La aplicación solo acepta conexiones del propio servidor (del proxy) |
| `SERVER_FORWARDHEADERSSTRATEGY=native` | Confía en las cabeceras `X-Forwarded-*` **solo** si vienen del propio servidor. Así sabe que el usuario entró por `https://asistencia.ejemplo.edu.co`, que es lo que necesitan el login y el QR. También marca la cookie de sesión como `Secure` |
| `ATTENDANCE_TIME_ZONE` | Zona de las horas que ve el usuario (reporte y pantalla del participante). En la base todo se guarda en UTC |
| `TZ` | Zona horaria del proceso (hora de los logs) |

Otras opciones, todas con un valor por defecto razonable (ver `application.yml`):

| Variable | Por defecto | Para qué |
|----------|-------------|----------|
| `ATTENDANCE_QR_WINDOWSECONDS` | 20 | Cada cuántos segundos cambia el QR |
| `ATTENDANCE_QR_TOLERANCEWINDOWS` | 1 | Ventanas anteriores aceptadas (latencia al escanear) |
| `ATTENDANCE_QR_LOGINGRACESECONDS` | 120 | Plazo entre el escaneo y el toque en "Registrar mi asistencia" (incluye el login si hacía falta) |
| `ATTENDANCE_SESSION_MAXDURATIONMINUTES` | 240 | Una sesión de asistencia olvidada se cierra sola pasado este tiempo |
| `ATTENDANCE_QR_IMAGESIZE` | 480 | Lado en píxeles de la imagen del QR |
| `ATTENDANCE_IMPORT_MAXFILESIZE` | 1MB | Tamaño máximo del CSV de inscritos (el servidor acepta hasta 10MB para poder explicar el error) |
| `ATTENDANCE_LOGIN_REQUIREVERIFIEDEMAIL` | true | Solo entran correos con `email_verified=true`. Ponerlo en `false` solo con un proveedor que no envía el claim y no deja editar el correo |

> **Nunca** pongas `SPRING_PROFILES_ACTIVE=dev` en producción: carga datos de prueba, acepta `gmail.com` y
> confía en cabeceras de cualquier origen.

---

## 6. Servicio systemd

Crea `/etc/systemd/system/attendance.service`:

```ini
[Unit]
Description=Attendance - registro de asistencia con QR
After=network-online.target postgresql.service
Wants=network-online.target

[Service]
User=attendance
Group=attendance
WorkingDirectory=/opt/attendance
EnvironmentFile=/etc/attendance/attendance.env
ExecStart=/usr/bin/java -Xms256m -Xmx512m -jar /opt/attendance/attendance.jar
# Java termina con 143 al recibir SIGTERM: es un cierre normal.
SuccessExitStatus=143
Restart=on-failure
RestartSec=10

# Endurecimiento: la aplicación no necesita escribir en disco ni ver /home.
NoNewPrivileges=true
ProtectSystem=strict
ProtectHome=true
PrivateTmp=true

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now attendance
sudo journalctl -u attendance -f      # sigue el log; Ctrl+C para salir
```

En el log deben aparecer `Successfully applied 4 migrations` (solo la primera vez) y `Started AttendanceApplication`.
Comprueba que responde localmente:

```bash
curl -s http://127.0.0.1:8080/ | grep "<h1>"     # debe mostrar el nombre de la institución
```

Si no arranca, el log dice por qué. Las causas más comunes están en [Problemas frecuentes](#problemas-frecuentes).

---

## 7. HTTPS con un proxy

Elige **una** de las dos opciones.

### Opción A: Caddy (recomendada, certificado automático)

```bash
sudo apt install -y caddy
```

Reemplaza el contenido de `/etc/caddy/Caddyfile`:

```
asistencia.ejemplo.edu.co {
    reverse_proxy 127.0.0.1:8080
}
```

```bash
sudo systemctl reload caddy
```

Caddy obtiene y renueva el certificado TLS solo, y envía las cabeceras `X-Forwarded-*` que la aplicación necesita.

### Opción B: Nginx + Certbot

```bash
sudo apt install -y nginx certbot python3-certbot-nginx
```

Crea `/etc/nginx/sites-available/attendance`:

```nginx
server {
    listen 80;
    server_name asistencia.ejemplo.edu.co;

    # La aplicación limita las importaciones CSV a 1 MB; con 2 MB aquí, ella da el mensaje de error.
    client_max_body_size 2m;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host              $host;
        proxy_set_header X-Forwarded-Host  $host;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header X-Forwarded-For   $proxy_add_x_forwarded_for;
    }
}
```

```bash
sudo ln -s /etc/nginx/sites-available/attendance /etc/nginx/sites-enabled/
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx -d asistencia.ejemplo.edu.co     # agrega HTTPS y la redirección desde HTTP
```

### Cortafuegos

```bash
sudo ufw allow OpenSSH
sudo ufw allow 80,443/tcp
sudo ufw enable
```

El puerto 8080 **no** se abre: la aplicación solo escucha en `127.0.0.1`.

---

## 8. Verificación final

Haz este recorrido con dos cuentas reales de la institución (una de instructor incluida en `INSTRUCTOR_EMAILS`):

- [ ] `https://asistencia.ejemplo.edu.co` muestra el nombre de la institución y el candado de HTTPS.
- [ ] Iniciar sesión con una cuenta **de otro dominio** muestra "tu correo no pertenece a la institución".
- [ ] El instructor entra, ve **Ir a mis cursos** e importa un CSV con sus inscritos.
- [ ] **Iniciar sesión de asistencia** muestra el QR grande y la cuenta regresiva.
- [ ] Desde un celular **con datos móviles** (fuera de la red del servidor), escanear registra la asistencia y el
      contador sube.
- [ ] Escanear sin haber iniciado sesión en el celular también funciona: pide el login y luego registra.
- [ ] **Cerrar sesión de asistencia** y descargar el CSV con los asistentes.
- [ ] Un participante que abre `/instructor/courses` ve "No tienes permiso".

---

## Operación

### Actualizar a una versión nueva

1. **Haz una copia de la base de datos** (ver abajo). Las migraciones solo avanzan; si algo sale mal, se vuelve
   restaurando la copia.
2. Compila con `mvn clean verify` y copia el jar como en el paso 4. Guarda el anterior:
   ```bash
   sudo cp /opt/attendance/attendance.jar /opt/attendance/attendance.jar.anterior
   sudo install -o root -g attendance -m 644 /tmp/attendance.jar /opt/attendance/attendance.jar
   sudo systemctl restart attendance
   ```
3. Revisa el log: Flyway aplica solo las migraciones nuevas.

Reiniciar cierra las sesiones de login abiertas: los usuarios tienen que volver a entrar. Evita hacerlo durante
una clase con una sesión de asistencia en curso.

> **Al pasar a la versión que decodifica el secreto del QR** (la clave HMAC pasó a ser los bytes del Base64
> decodificado), los QR de las sesiones de asistencia abiertas en ese momento dejan de validar. Ciérralas
> (o espera a que no haya clases) antes de actualizar.

### Copias de seguridad

Copia diaria con `cron`, guardando 30 días:

```bash
sudo mkdir -p /var/backups/attendance && sudo chown postgres /var/backups/attendance
sudo -u postgres crontab -e
```

```
0 3 * * * pg_dump -Fc attendance > /var/backups/attendance/attendance-$(date +\%F).dump && find /var/backups/attendance -name '*.dump' -mtime +30 -delete
```

Restaurar (con la aplicación detenida):

```bash
sudo systemctl stop attendance
sudo -u postgres pg_restore --clean --if-exists -d attendance /var/backups/attendance/attendance-AAAA-MM-DD.dump
sudo systemctl start attendance
```

Guarda también copias **fuera del servidor**: una copia en el mismo disco no protege contra la pérdida del servidor.

### Logs

```bash
sudo journalctl -u attendance --since today
sudo journalctl -u attendance -p warning     # solo advertencias y errores
```

La aplicación registra:

- `WARN`: logins rechazados (con el código y el dominio, nunca el correo completo ni el token), accesos
  denegados a las páginas de instructor (con el `sub` del usuario), intentos de abrir o cerrar sesiones
  ajenas, errores de lectura de archivos y choques entre importaciones simultáneas.
- `INFO`: sesiones abiertas y cerradas (ids de sesión y curso) y el resumen de cada importación.

### Cambiar el secreto del proveedor de login

Algunos proveedores (por ejemplo Entra ID) hacen vencer el *client secret*. Antes de que venza:
crea uno nuevo en el proveedor, actualiza `OIDC_CLIENT_SECRET` en `/etc/attendance/attendance.env` y
ejecuta `sudo systemctl restart attendance`.

---

## Lista de seguridad

- [ ] Sin `SPRING_PROFILES_ACTIVE=dev` (ni `.env`) en el servidor.
- [ ] `/etc/attendance/attendance.env` con permisos `640` y dueño `root:attendance`.
- [ ] La aplicación corre como el usuario `attendance`, no como `root`.
- [ ] Solo los puertos 22, 80 y 443 abiertos; PostgreSQL y el 8080 solo locales.
- [ ] `ATTENDANCE_ALLOWEDEMAILDOMAINS` solo con los dominios de la institución.
- [ ] `INSTRUCTOR_EMAILS` con la lista mínima de profesores.
- [ ] `ATTENDANCE_TOKEN_KEY` generada con `openssl rand -base64 32`, distinta de la de desarrollo y fuera de cualquier repositorio.
- [ ] `SERVER_FORWARDHEADERSSTRATEGY=native` y `SERVER_ADDRESS=127.0.0.1` (nunca `framework` en producción).
- [ ] Copias de seguridad automáticas, guardadas también fuera del servidor.

---

## Limitaciones conocidas

- **Una sola instancia.** Las sesiones de login se guardan en la memoria del proceso. No ejecutes dos copias
  detrás de un balanceador sin sesiones persistentes, y ten en cuenta que reiniciar cierra las sesiones abiertas.
  Para el volumen de una facultad, una instancia es suficiente.

---

## Problemas frecuentes

| Síntoma | Causa probable |
|---------|----------------|
| No arranca: `'url' must start with "jdbc"` | Falta `DB_URL`, o systemd no está leyendo el archivo de variables (revisa `EnvironmentFile`) |
| No arranca: `Falta configurar client-id (OIDC_CLIENT_ID)` o `client-secret (OIDC_CLIENT_SECRET)` | Falta esa variable en `/etc/attendance/attendance.env`. Agrégala y reinicia |
| No arranca: `Connection to localhost:5432 refused` o `password authentication failed` | PostgreSQL apagado, o `DB_USER`/`DB_PASSWORD` no coinciden con el paso 3 |
| No arranca: `must be greater than 0` / `debe ser mayor que 0` en una propiedad `attendance.*` | Una variable `ATTENDANCE_*` tiene un valor inválido |
| No arranca: error al descargar la configuración del issuer | `OIDC_ISSUER_URI` mal escrito, o el servidor no tiene salida a internet hacia el proveedor |
| El proveedor dice `redirect_uri_mismatch` | La URI registrada no es exactamente `https://<dominio>/login/oauth2/code/oidc` |
| El proveedor recibe `http://` o `127.0.0.1:8080` como URI de redirección | Falta `SERVER_FORWARDHEADERSSTRATEGY=native`, o el proxy no envía `X-Forwarded-Proto` |
| "Tu cuenta no tiene un correo válido asociado" | El token no trae el claim `email` (en Entra ID, agrégalo como *optional claim*) |
| "Tu correo no pertenece a la institución" con una cuenta institucional | El dominio no está en `ATTENDANCE_ALLOWEDEMAILDOMAINS` (o la cuenta usa un subdominio distinto) |
| El instructor entra pero no ve "Ir a mis cursos" | Su correo no está en `INSTRUCTOR_EMAILS` y aún no tiene cursos |
| "QR inválido o vencido" con frecuencia | La cuenta regresiva de la proyección usa el reloj del computador que proyecta: si está desfasado respecto al servidor, el QR se cambia a destiempo. Activa la hora automática en ese computador, y en el servidor con `sudo timedatectl set-ntp true` |
| La importación CSV falla con archivos grandes | El límite es 1 MB; divide el archivo |
