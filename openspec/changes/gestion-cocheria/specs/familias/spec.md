# Spec Delta

## Purpose

Representar asociados y vínculos familiares con información de contacto completa, un titular obligatorio y una cobertura de plan asignada a cada grupo.

## ADDED Requirements

### Requirement: Composición y datos obligatorios
Cada grupo SHALL tener exactamente un titular y un único plan asignado; un mismo plan SHALL poder asociarse a varios grupos. Cada integrante SHALL registrar DNI, nombre y apellido, fecha de nacimiento, teléfono y dirección; los demás miembros SHALL poder clasificarse como cónyuge, hijo o adherente con descripción del vínculo. El rango de edad del plan SHALL ser informativo y no SHALL impedir su asignación.

#### Scenario: Alta familiar
- **WHEN** se registra titular, cónyuge, hijo y adherente con sus datos y un plan existente
- **THEN** el grupo conserva sus cuatro integrantes y exactamente un plan

#### Scenario: Plan compartido y edad informativa
- **WHEN** dos grupos con integrantes de cualquier edad solicitan el mismo plan
- **THEN** ambos grupos quedan asociados al plan sin rechazo por rango etario

#### Scenario: Falta de titular
- **WHEN** se intenta registrar un grupo sin titular o con dos titulares
- **THEN** el servidor rechaza la operación sin persistir un grupo parcial

### Requirement: Gestión de asociados
El sistema SHALL permitir consultar, modificar y dar de baja grupos y SHALL evitar que un mismo DNI figure dos veces en el padrón.

#### Scenario: DNI repetido
- **WHEN** se registra un integrante con DNI perteneciente a otro grupo
- **THEN** la operación se rechaza por conflicto
