# La Cochería — backend

API REST para gestión de asociados, planes funerarios y cuotas. Java 25, Spring Boot 4.2.0, Spring Security, JPA. Requisitos y escenarios en `openspec/changes/gestion-cocheria/`.

## Inicio local

Requiere JDK 25 y Maven. No existen contraseñas de fábrica. En una base sin usuarios, las credenciales del administrador inicial son obligatorias:

```bash
export JAVA_HOME=/ruta/al/jdk-25
export JWT_SECRET='una-clave-aleatoria-de-al-menos-32-bytes'
export APP_ADMIN_USERNAME='admin'
export APP_ADMIN_PASSWORD='una-contraseña-segura'
mvn spring-boot:run
```

La base local predeterminada es H2 persistente en `./data/` (excluida de Git). Para PostgreSQL, configurar `DB_URL=jdbc:postgresql://host:5432/lacocheria`, `DB_USER`, `DB_PASSWORD` y gestionar el esquema con migraciones antes de producción. `DDL_AUTO=update` es sólo para desarrollo. Cambiar `JWT_SECRET` invalida los tokens existentes. Ejecutar pruebas con `mvn test` usando JDK 25.

Para servir el frontend desde otro origen, configurar `APP_CORS_ORIGINS` con una lista de orígenes exactos separados por comas (por ejemplo `http://localhost:4200,https://gestion.ejemplo.com`). Sin esta variable sólo se recomienda el proxy `/api` bajo el mismo origen.

## Inicio con Docker

Clonar `LaCocheria` y `lacocheria_front` como directorios hermanos. Docker Compose construye ambos proyectos, publica únicamente el frontend en `http://localhost:8092/` y conserva H2 en el volumen `lacocheria_backend-data`:

```bash
cd LaCocheria
# Crear .env (excluido de Git) con JWT_SECRET (mínimo 32 bytes),
# APP_ADMIN_USERNAME y APP_ADMIN_PASSWORD. Se usan sólo para crear
# el administrador cuando la base aún no tiene usuarios.
docker compose up -d --build
```

La web sirve `/api` mediante nginx hacia el backend en la red interna; el backend no tiene puerto publicado. Para detener sin borrar la base: `docker compose down`. No usar esta configuración H2 con `DDL_AUTO=update` como despliegue de producción.

### Servidor Windows con PostgreSQL

Usar los repositorios hermanos y `compose.server.yaml` **además** de `compose.yaml`; el Compose base sin el segundo archivo sigue siendo el entorno local con H2. En el servidor, `C:\apps\lacocheria\.env` (fuera de Git) contiene `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `JWT_SECRET`, `APP_ADMIN_USERNAME` y `APP_ADMIN_PASSWORD`. No copiar datos H2 a una base PostgreSQL vacía sin una migración explícita.

```powershell
docker compose --env-file C:\apps\lacocheria\.env -f compose.yaml -f compose.server.yaml up -d --build
```

PostgreSQL 17 conserva sus datos en el volumen `lacocheria_postgres-data`; `docker compose down` no lo borra, pero `down -v` sí. El backend escucha sólo en `127.0.0.1:8080` y nginx publica el frontend en `127.0.0.1:8092`. En este servidor, Windows redirige `100.94.228.38:80` a `127.0.0.1:8092` y el firewall limita la entrada a la red Tailscale (`100.64.0.0/10`). `http://100.94.228.38/` no tiene TLS: no exponerlo a Internet sin dominio, certificado y proxy HTTPS. Antes de alojar datos irremplazables, establecer copias de seguridad verificadas de PostgreSQL; este despliegue no incluye backups ni migraciones versionadas de esquema (`DDL_AUTO=update`).

## GitHub Actions

`.github/workflows/backend.yml` ejecuta `mvn verify` en pull requests y en `main`. Si las pruebas pasan en `main` (o se lanza manualmente desde `main`), el runner autohospedado Windows reconstruye el backend con ambos archivos Compose, iniciando PostgreSQL si hace falta, sin ejecutar `down` ni borrar datos. Comprueba que `/api/plans` responde `401` sin sesión.

En ambos repositorios, `DEPLOY_ENV_FILE` apunta a `C:\apps\lacocheria\.env`. El archivo no se sube a Git; debe ser legible por la cuenta del runner. Los runners tienen etiquetas `self-hosted` y `Windows`, acceso a Docker Desktop en modo Linux y Docker Compose, y descargan ambos repositorios como directorios hermanos. Los workflows serializan los despliegues con un mutex de Windows y no ejecutan pull requests en el servidor. Docker Desktop no tiene soporte oficial en Windows Server y depende de la sesión de escritorio que inicia su motor Linux: comprobar su arranque tras reiniciar el host. Las cuentas de los servicios runner usan `LocalSystem` para acceder al motor Docker; no permitir código no confiable en `main` o en workflows por el alcance de esos privilegios.

## Endpoints

Todos requieren `Authorization: Bearer <token>`, excepto `POST /api/auth/login`. El cuerpo del login es `{"username":"admin","password":"..."}`; la respuesta incluye token firmado (vence a las 6 horas), `username` y `role` para la navegación frontend. El Administrador gestiona `/api/users` (GET, POST, PUT `/{id}`, DELETE `/{id}`, PUT `/{id}/status` con `{"active":false}` o `{"active":true}`), con roles `ADMINISTRADOR`, `CONTADOR`, `VENDEDOR`, `COBRADOR`. La respuesta de usuario incluye `id`, `username`, `role` y `active`; no incluye nombre personal ni último acceso. La suspensión rechaza tanto nuevos inicios de sesión como tokens existentes (401); las cuentas anteriores permanecen activas tras migrar. Se rechaza suspender, eliminar o quitarse el rol de administrador a uno mismo, así como renombrar la propia cuenta durante una sesión; tampoco se puede suspender, eliminar o degradar al último administrador activo.

- `/api/plans` — GET listado activo por defecto; GET `?active=false` listado archivado (filtro opcional, sin cambiar clientes actuales), GET `/{id}`, POST alta, PUT `/{id}` datos y beneficios, DELETE `/{id}` archivo lógico. Cada plan incluye parcela y cremación; el titular elige una alternativa al inscribir su grupo. Tarifas: GET y POST `/{id}/tariffs`. Sólo el Administrador modifica planes.
- `/api/families` — GET listado, GET `/{id}`, POST, PUT `/{id}`, DELETE `/{id}` (baja definitiva sólo si no existen cuotas; 409 Conflict si tiene cuotas, para conservar íntegro el historial de cobros). Escritura: Administrador o Vendedor. Cada integrante requiere `birthDate` (AAAA-MM-DD), además de DNI y datos de contacto; se registra sin aplicar todavía el límite de edad del plan. Un grupo tiene un titular y un plan; el titular elige `funeralService` (`PARCELA` o `CREMACION`) al registrar el grupo. Los grupos anteriores sin elección explícita devuelven `null` hasta que se actualicen, sin inferir su preferencia desde el antiguo plan. Un plan del catálogo puede cubrir varios grupos.
- `/api/installments` — POST cuota mensual, GET `?familyId=...`, GET `/{id}`, POST `/{id}/payments` pago manual. Escritura: Administrador, Contador o Cobrador. Se aceptan pagos atrasados desde el primer día del mes facturado. `method` es opcional en la solicitud (`EFECTIVO`, `TRANSFERENCIA`, `DEBITO`, `CREDITO`), se persiste y se devuelve en cada pago; los pagos anteriores sin método conservan `method: null`. `reference` sigue siendo obligatoria en la API.

El portal calcula los grupos vinculados a un plan a partir de `GET /api/families` (`planId`); no hay estado activo/inactivo individual en los grupos. En un plan activo, el KPI de grupos activos equivale a los grupos registrados que lo usan; el aviso para archivar muestra todos los grupos vinculados. Archivar no elimina sus registros.

Al actualizar una instalación anterior, se conserva la descripción de cada plan pero se elimina su antigua opción excluyente. Revisar manualmente las descripciones que sólo mencionaban parcela o sólo cremación: ahora deben describir ambas alternativas.

### Ejemplo de flujo

```json
POST /api/plans
{"name":"Integral","minAge":0,"maxAge":99,"funeralDetails":"Parcela o cremación según elección del titular","benefits":[{"type":"MEDICO","description":"Consultas","discountPercent":null},{"type":"FARMACIA","description":"Descuento","discountPercent":20},{"type":"ENFERMERIA","description":"Atención","discountPercent":10}],"tariff":{"effectiveFrom":"2026-01-01","monthlyFee":10000,"adherentFee":2000}}

POST /api/families
{"planId":1,"funeralService":"CREMACION","members":[{"dni":"31000001","name":"Ana Titular","birthDate":"1960-05-10","phone":"111111","address":"Calle 1","relationship":"TITULAR"},{"dni":"31000002","name":"Luis Nieto","birthDate":"2004-08-22","phone":"222222","address":"Calle 2","relationship":"ADHERENTE","relationshipDescription":"Nieto"}]}

POST /api/installments
{"familyId":1,"period":"2026-12"}

POST /api/installments/1/payments
{"amount":12000,"paymentDate":"2026-12-31","method":"EFECTIVO","reference":"CAJA-001"}
```

La caja presencial propone hoy como fecha, calcula saldo y vuelto en efectivo y genera una referencia interna si no se proporciona una. Transferencia y tarjetas exigen referencia ingresada por el operador. El método identifica cómo se registró el cobro; esta API **no procesa** transferencias ni tarjetas y no ofrece anulación de pagos. Los comprobantes imprimibles son constancias internas, no facturas fiscales.

Tarifas nuevas: `POST /api/plans/{id}/tariffs` con `{"effectiveFrom":"2026-07-01","monthlyFee":12000,"adherentFee":2500}`. La vigencia debe ser el **día 1** del mes y estar al menos seis meses después de la anterior; se puede registrar el ajuste **cualquier día**. El precio afecta a todos los grupos con ese plan: las cuotas abiertas desde el mes de vigencia se recalculan y auditan; las ya pagadas no se modifican. Si la cuota parcial se reduce por debajo de lo cobrado, se conservan esos pagos y la cuota queda pagada sin saldo pendiente; no se automatizan devoluciones. Los pagos manuales pueden ser posteriores al mes facturado, pero no anteriores; no se aceptan duplicados de cuotas ni pagos nuevos superiores al saldo. Métodos de pago externos no están implementados.
