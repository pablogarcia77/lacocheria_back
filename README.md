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

## GitHub Actions

`.github/workflows/backend.yml` ejecuta `mvn verify` en pull requests y en `main`. Si las pruebas pasan en `main` (o se lanza manualmente desde `main`), el runner autohospedado Linux construye y reinicia **sólo** el backend mediante Docker Compose. Usa la misma pila `lacocheria` y conserva el volumen `lacocheria_backend-data`; no ejecuta `down` ni borra datos.

En **ambos** repositorios, configurar la variable de GitHub Actions `DEPLOY_ENV_FILE` con la ruta **absoluta** al `.env` ya existente en el servidor (por ejemplo `/srv/lacocheria/.env`). El archivo debe ser legible por el usuario del runner y contener `JWT_SECRET`, `APP_ADMIN_USERNAME` y `APP_ADMIN_PASSWORD`; no subirlo al repositorio. El runner debe estar registrado con etiquetas `self-hosted` y `Linux`, tener Docker Compose v2, `flock` y acceso al daemon de Docker. Ambos repositorios deben ser accesibles para el checkout del runner. Antes del primer despliegue automatizado, iniciar la pila completa una vez con `docker compose up -d --build` desde los dos repositorios hermanos y el `.env` del servidor. Luego los workflows actualizan cada servicio por separado; no publicar `backend-data` ni cambiar el nombre del proyecto Compose.
El runner necesita además `curl`: el despliegue comprueba que `/api/plans` responda `401` sin sesión antes de declararse correcto.
Antes de habilitar el despliegue, publicar en `main` todos los archivos necesarios para la construcción: `compose.yaml`, `Dockerfile` y `.dockerignore` del backend, además de las fuentes y el `Dockerfile` y `nginx.conf` del frontend. Los checkouts de Actions usan GitHub, no los directorios locales del desarrollador ni los repositorios del servidor.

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
