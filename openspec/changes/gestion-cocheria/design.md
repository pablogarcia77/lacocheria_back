# Design

## Context

Servicio nuevo sin contratos previos. Persistencia relacional y autenticación stateless; ejecución local sencilla con H2 en archivo y posibilidad de configurar PostgreSQL mediante variables JDBC.

## Decisions

- Java 25, Spring Boot 4.2, Maven, Spring Web MVC, Security y Data JPA. Las restricciones de integridad se aplican en API y base de datos donde corresponde.
- JWT HMAC con secreto provisto por entorno y BCrypt para contraseñas. El administrador inicial exige credenciales externas; no se publican credenciales por defecto.
- El catálogo de planes es compartido entre familias: exactamente un plan por grupo, reutilizable por muchos grupos. Cada integrante registra nacimiento; el rango etario es informativo y no bloquea la asignación.
- Cada plan incluye parcela y cremación; el titular escoge una alternativa al registrar su grupo. Los grupos previos sin elección explícita permanecen sin elección registrada hasta su actualización; el valor anterior del plan no permite inferir la voluntad del titular.
- Precio mensual y cargo por adherente comparten versión tarifaria vigente desde el primer día de un mes, con mínimo seis meses entre versiones; el Administrador puede cargar el cambio cualquier día. Al cargar un precio se recalculan las cuotas abiertas desde el mes de vigencia y se audita importe anterior/nuevo; las ya pagadas quedan fijas. Si una cuota parcial reduce su importe por debajo de lo ya percibido, se preserva el cobro y la cuota queda pagada sin saldo; no se registra devolución automática.
- Las cuotas se generan bajo demanda por período; no se agenda emisión automática. Un pago manual admite fechas desde el primer día del período en adelante, incluso meses posteriores, y no puede exceder su saldo. El método de pago es opcional para solicitudes antiguas y nulo en cobros previos sin registrar; es un dato informativo, no un procesamiento bancario. No existe anulación de pagos.

## Risks / Trade-offs

- El plan no es exclusivo de una familia; se permiten pagos atrasados. Los ajustes de cuotas abiertas preservan un historial de importes, y las cuotas pagadas permanecen como comprobantes inmutables.
- H2 local permite probar sin infraestructura; despliegue productivo requiere PostgreSQL, migraciones y backups antes de operar con datos reales.
