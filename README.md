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

## Endpoints

Todos requieren `Authorization: Bearer <token>`, excepto `POST /api/auth/login`. El cuerpo del login es `{"username":"admin","password":"..."}`; la respuesta incluye token firmado (vence a las 6 horas), `username` y `role` para la navegación frontend. El Administrador gestiona `/api/users` (GET, POST, PUT `/{id}`, DELETE `/{id}`), con roles `ADMINISTRADOR`, `CONTADOR`, `VENDEDOR`, `COBRADOR`.

- `/api/plans` — GET listado, GET `/{id}`, POST alta, PUT `/{id}` datos y beneficios, DELETE `/{id}` archivo lógico. Tarifas: GET y POST `/{id}/tariffs`. Sólo el Administrador modifica planes.
- `/api/families` — GET listado, GET `/{id}`, POST, PUT `/{id}`, DELETE `/{id}`. Escritura: Administrador o Vendedor. Cada integrante requiere `birthDate` (AAAA-MM-DD), además de DNI y datos de contacto; se registra sin aplicar todavía el límite de edad del plan. Un grupo tiene un titular y un plan; un plan del catálogo puede cubrir varios grupos.
- `/api/installments` — POST cuota mensual, GET `?familyId=...`, GET `/{id}`, POST `/{id}/payments` pago manual. Escritura: Administrador, Contador o Cobrador. Se aceptan pagos atrasados desde el primer día del mes facturado.

### Ejemplo de flujo

```json
POST /api/plans
{"name":"Integral","minAge":0,"maxAge":99,"funeralService":"CREMACION","funeralDetails":"Cremación incluida","benefits":[{"type":"MEDICO","description":"Consultas","discountPercent":null},{"type":"FARMACIA","description":"Descuento","discountPercent":20},{"type":"ENFERMERIA","description":"Atención","discountPercent":10}],"tariff":{"effectiveFrom":"2026-01-01","monthlyFee":10000,"adherentFee":2000}}

POST /api/families
{"planId":1,"members":[{"dni":"31000001","name":"Ana Titular","birthDate":"1960-05-10","phone":"111111","address":"Calle 1","relationship":"TITULAR"},{"dni":"31000002","name":"Luis Nieto","birthDate":"2004-08-22","phone":"222222","address":"Calle 2","relationship":"ADHERENTE","relationshipDescription":"Nieto"}]}

POST /api/installments
{"familyId":1,"period":"2026-12"}

POST /api/installments/1/payments
{"amount":12000,"paymentDate":"2026-12-31","reference":"Recibo 001"}
```

Tarifas nuevas: `POST /api/plans/{id}/tariffs` con `{"effectiveFrom":"2026-07-01","monthlyFee":12000,"adherentFee":2500}`. La vigencia debe ser el **día 1** del mes y estar al menos seis meses después de la anterior; se puede registrar el ajuste **cualquier día**. El precio afecta a todos los grupos con ese plan: las cuotas abiertas desde el mes de vigencia se recalculan y auditan; las ya pagadas no se modifican. Si la cuota parcial se reduce por debajo de lo cobrado, se conservan esos pagos y la cuota queda pagada sin saldo pendiente; no se automatizan devoluciones. Los pagos manuales pueden ser posteriores al mes facturado, pero no anteriores; no se aceptan duplicados de cuotas ni pagos nuevos superiores al saldo. Métodos de pago externos no están implementados.
