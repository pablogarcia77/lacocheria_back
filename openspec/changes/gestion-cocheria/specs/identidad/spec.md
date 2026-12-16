# Spec Delta

## Purpose

Restringir operaciones sensibles a usuarios identificados y autorizados, con una sesión temporal y roles explícitos para cada función operativa.

## ADDED Requirements

### Requirement: Autenticación y expiración
El sistema SHALL autenticar credenciales con contraseñas cifradas y emitir un token firmado que expire exactamente seis horas después de su emisión; SHALL rechazar tokens ausentes, alterados o expirados en recursos protegidos.

#### Scenario: Inicio de sesión válido
- **WHEN** un usuario activo presenta usuario y contraseña correctos
- **THEN** recibe un token válido durante seis horas y su rol

#### Scenario: Acceso inválido
- **WHEN** un cliente presenta contraseña incorrecta o token inválido
- **THEN** el acceso al recurso protegido es denegado sin revelar credenciales

### Requirement: Usuarios y autorización
El sistema SHALL permitir al Administrador administrar usuarios con roles Administrador, Contador, Vendedor y Cobrador; SHALL impedir que otros roles administren usuarios y planes.

#### Scenario: Gestión restringida
- **WHEN** un Vendedor intenta modificar un plan o un usuario
- **THEN** el servidor responde acceso prohibido
