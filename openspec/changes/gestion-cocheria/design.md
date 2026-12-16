# Design

## Context

Servicio nuevo sin contratos previos. Persistencia relacional y autenticación stateless; ejecución local sencilla con H2 en archivo y posibilidad de configurar PostgreSQL mediante variables JDBC.

## Decisions

- Java 25, Spring Boot 4.2, Maven, Spring Web MVC, Security y Data JPA. Las restricciones de integridad se aplican en API y base de datos donde corresponde.
- JWT HMAC con secreto provisto por entorno y BCrypt para contraseñas. El administrador inicial exige credenciales externas; no se publican credenciales por defecto.
- El catálogo de planes es compartido entre familias: exactamente un plan por grupo, reutilizable por muchos grupos. Cada integrante registra nacimiento; el rango etario es informativo y no bloquea la asignación.
- Precio mensual y cargo por adherente comparten versión tarifaria vigente desde el primer día de un mes, con mínimo seis meses entre versiones. Al cargar un nuevo precio se recalculan las cuotas abiertas del plan desde el mes de vigencia y se audita importe anterior/nuevo; las pagadas quedan fijas y el cambio se rechaza si produce sobrepago.
- Las cuotas se generan bajo demanda por período; no se agenda emisión automática. Un pago manual admite fechas desde el primer día del período en adelante, incluso meses posteriores, y no puede exceder su saldo. Otros medios de pago quedan fuera de alcance.

## Risks / Trade-offs

- El plan no es exclusivo de una familia; se permiten pagos atrasados. Los ajustes de cuotas abiertas preservan un historial de importes, y las cuotas pagadas permanecen como comprobantes inmutables.
- H2 local permite probar sin infraestructura; despliegue productivo requiere PostgreSQL, migraciones y backups antes de operar con datos reales.
