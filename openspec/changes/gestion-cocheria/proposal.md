# Proposal

## Why

La gestión de asociados, planes y cobros requiere una API persistente con trazabilidad de tarifas y acceso restringido por funciones. El repositorio está vacío y necesita un contrato funcional antes de implementar el servicio.

## What Changes

- Incorporar autenticación JWT de seis horas y administración de usuarios con cuatro roles.
- Registrar grupos familiares con titular obligatorio, integrantes y adherentes; asignar un plan vigente por grupo.
- Administrar planes con rango etario, prestación funeraria, beneficios y tarifas históricas (cuota y cargo por adherente).
- Generar cuotas mensuales y registrar pagos manuales con control de duplicados y trazabilidad.

## Capabilities

### New Capabilities
- `identidad`: usuarios, roles y autenticación.
- `familias`: asociados, composición familiar y plan asignado.
- `planes`: catálogo, beneficios y vigencia de precios.
- `cobranzas`: cuotas mensuales y pagos manuales.

### Modified Capabilities

Ninguna.

## Impact

API REST Java 25/Spring Boot 4, Spring Security, JPA, base H2 local configurable para PostgreSQL, Maven y especificaciones OpenSpec. Los endpoints administrativos se restringen al rol Administrador; no se implementan proveedores externos de pago.
