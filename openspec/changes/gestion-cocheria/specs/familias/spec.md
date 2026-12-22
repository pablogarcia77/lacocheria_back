# Spec Delta

## Purpose

Representar asociados y vínculos familiares con información de contacto completa, un titular obligatorio y una cobertura de plan asignada a cada grupo.

## ADDED Requirements

### Requirement: Composición y datos obligatorios
Cada grupo SHALL tener exactamente un titular y un único plan asignado; un mismo plan SHALL poder asociarse a varios grupos. El titular SHALL elegir parcela o cremación para su grupo al inscribirse, sin cambiar las alternativas incluidas en el plan. Cada integrante SHALL registrar DNI, nombre y apellido, fecha de nacimiento, teléfono y dirección; los demás miembros SHALL poder clasificarse como cónyuge, hijo o adherente con descripción del vínculo. El rango de edad del plan SHALL ser informativo y no SHALL impedir su asignación.

#### Scenario: Alta familiar
- **WHEN** se registra titular, cónyuge, hijo y adherente con sus datos, un plan existente y la elección del titular
- **THEN** el grupo conserva sus cuatro integrantes, exactamente un plan y su opción de parcela o cremación

#### Scenario: Plan compartido y edad informativa
- **WHEN** dos grupos con integrantes de cualquier edad solicitan el mismo plan
- **THEN** ambos grupos quedan asociados al plan sin rechazo por rango etario

#### Scenario: Falta de titular
- **WHEN** se intenta registrar un grupo sin titular o con dos titulares
- **THEN** el servidor rechaza la operación sin persistir un grupo parcial

#### Scenario: Elección ausente
- **WHEN** se intenta crear o actualizar un grupo sin indicar la alternativa elegida por el titular
- **THEN** el servidor rechaza la operación sin cambiar los datos del grupo

#### Scenario: Grupos anteriores
- **WHEN** se consulta un grupo registrado antes de permitir la elección por el titular
- **THEN** se informa que su elección aún no consta y se solicita al editarlo; no se deduce del antiguo plan

### Requirement: Gestión de asociados
El sistema SHALL permitir consultar, modificar y dar de baja grupos y SHALL evitar que un mismo DNI figure dos veces en el padrón.

#### Scenario: DNI repetido
- **WHEN** se registra un integrante con DNI perteneciente a otro grupo
- **THEN** la operación se rechaza por conflicto

#### Scenario: Proteger cuotas al dar de baja
- **WHEN** se intenta eliminar un grupo con alguna cuota registrada, pagada o pendiente
- **THEN** el servidor devuelve 409 y conserva grupo, integrantes, cuotas y pagos; si no hay cuotas, se permite la baja definitiva
