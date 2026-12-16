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

## Endpoints

Todos requieren `Authorization: Bearer <token>`, excepto `POST /api/auth/login`. El cuerpo del login es `{"username":"admin","password":"..."}`; el token firmado vence a las 6 horas. El Administrador gestiona `/api/users` (GET, POST, PUT `/{id}`, DELETE `/{id}`), con roles `ADMINISTRADOR`, `CONTADOR`, `VENDEDOR`, `COBRADOR`.

- `/api/plans` — GET listado, GET `/{id}`, POST alta, PUT `/{id}` datos y beneficios, DELETE `/{id}` archivo lógico. Tarifas: GET y POST `/{id}/tariffs`. Sólo el Administrador modifica planes.
- `/api/families` — GET listado, GET `/{id}`, POST, PUT `/{id}`, DELETE `/{id}`. Escritura: Administrador o Vendedor. Un grupo tiene un titular y un plan; un plan del catálogo puede cubrir varios grupos.
- `/api/installments` — POST cuota mensual, GET `?familyId=...`, GET `/{id}`, POST `/{id}/payments` pago manual. Escritura: Administrador, Contador o Cobrador. Una cuota conserva su importe inicial incluso después de actualizar tarifas.

### Ejemplo de flujo

```json
POST /api/plans
{"name":"Integral","minAge":0,"maxAge":99,"funeralService":"CREMACION","funeralDetails":"Cremación incluida","benefits":[{"type":"MEDICO","description":"Consultas","discountPercent":null},{"type":"FARMACIA","description":"Descuento","discountPercent":20},{"type":"ENFERMERIA","description":"Atención","discountPercent":10}],"tariff":{"effectiveFrom":"2026-01-01","monthlyFee":10000,"adherentFee":2000}}

POST /api/families
{"planId":1,"members":[{"dni":"31000001","name":"Ana Titular","phone":"111111","address":"Calle 1","relationship":"TITULAR"},{"dni":"31000002","name":"Luis Nieto","phone":"222222","address":"Calle 2","relationship":"ADHERENTE","relationshipDescription":"Nieto"}]}

POST /api/installments
{"familyId":1,"period":"2026-12"}

POST /api/installments/1/payments
{"amount":12000,"paymentDate":"2026-12-31","reference":"Recibo 001"}
```

Tarifas nuevas: `POST /api/plans/{id}/tariffs` con `{"effectiveFrom":"2026-07-01","monthlyFee":12000,"adherentFee":2500}`; la siguiente vigencia debe estar al menos seis meses después de la última. Los pagos manuales sólo se registran entre el día 1 y el último día del mes facturado; no se aceptan duplicados de cuotas ni sobrepagos. Métodos de pago externos no están implementados.
