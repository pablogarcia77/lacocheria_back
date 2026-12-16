# Design

## Context

Servicio nuevo sin contratos previos. Persistencia relacional y autenticación stateless; ejecución local sencilla con H2 en archivo y posibilidad de configurar PostgreSQL mediante variables JDBC.

## Decisions

- Java 25, Spring Boot 4.2, Maven, Spring Web MVC, Security y Data JPA. Las restricciones de integridad se aplican en API y base de datos donde corresponde.
- JWT HMAC con secreto provisto por entorno y BCrypt para contraseñas. El administrador inicial exige credenciales externas; no se publican credenciales por defecto.
- El catálogo de planes es compartido entre familias: «1 a 1» se interpreta como exactamente un plan por grupo, no un plan exclusivo por familia (permitiría reutilizar coberturas).
- Precio mensual y cargo por adherente comparten versión tarifaria por fecha de vigencia; cada cuota guarda su importe como snapshot. Ajustes con vigencias separadas al menos seis meses.
- Las cuotas se generan bajo demanda por período; no se agenda emisión automática. Un pago manual sólo pertenece al mes de la cuota y no puede exceder su saldo. Otros medios de pago quedan fuera de alcance.

## Risks / Trade-offs

- La interpretación de exclusividad de planes y de la ventana de cobro deberá confirmarse con negocio antes de incorporar facturación automática o cobro tardío.
- H2 local permite probar sin infraestructura; despliegue productivo requiere PostgreSQL, migraciones y backups antes de operar con datos reales.
