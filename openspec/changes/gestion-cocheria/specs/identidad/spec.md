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

#### Scenario: Suspensión revoca accesos existentes
- **WHEN** el Administrador suspende una cuenta desde `/api/users/{id}/status`
- **THEN** sus credenciales y los tokens emitidos previamente reciben 401 hasta que la cuenta sea reactivada

### Requirement: Usuarios y autorización
El sistema SHALL permitir al Administrador administrar usuarios con roles Administrador, Contador, Vendedor y Cobrador; SHALL impedir que otros roles administren usuarios y planes.

#### Scenario: Gestión restringida
- **WHEN** un Vendedor intenta modificar un plan o un usuario
- **THEN** el servidor responde acceso prohibido

#### Scenario: Evitar pérdida de administración
- **WHEN** se intenta suspender, eliminar, degradar o renombrar la propia cuenta administradora, o suspender, eliminar o degradar al último administrador activo
- **THEN** el servidor rechaza la operación sin modificar cuentas; el cambio de contraseña de la propia cuenta permanece permitido
