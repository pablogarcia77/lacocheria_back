# Spec Delta

## Purpose

Administrar coberturas funerarias, beneficios asociados y tarifas vigentes e históricas sin perder las condiciones económicas previas.

## ADDED Requirements

### Requirement: Catálogo y prestaciones
El Administrador SHALL poder crear, consultar, modificar y dar de baja planes con nombre, rango de edad inclusive, parcela o cremación y descripción de la prestación; SHALL poder gestionar beneficios médicos y descuentos de farmacia y enfermería.

#### Scenario: Alta de plan
- **WHEN** el Administrador registra un plan con rango de edad válido, prestación y beneficios
- **THEN** el plan queda disponible para asignación a grupos familiares

### Requirement: Historial de tarifas
Cada plan SHALL registrar una cuota mensual y un monto fijo por adherente con fecha de vigencia; SHALL conservar las tarifas anteriores para consulta. Los ajustes posteriores SHALL respetar un intervalo mínimo de seis meses entre fechas de vigencia.

#### Scenario: Actualización semestral
- **WHEN** el Administrador registra una tarifa con vigencia al menos seis meses después de la anterior
- **THEN** se conserva la anterior y se utiliza la nueva desde su fecha de vigencia

#### Scenario: Cambio prematuro
- **WHEN** se intenta registrar otra tarifa con vigencia anterior a los seis meses
- **THEN** el sistema rechaza el cambio
