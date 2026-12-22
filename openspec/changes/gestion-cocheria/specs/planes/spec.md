# Spec Delta

## Purpose

Administrar coberturas funerarias, beneficios asociados y tarifas vigentes e históricas sin perder las condiciones económicas previas.

## ADDED Requirements

### Requirement: Catálogo y prestaciones
El Administrador SHALL poder crear, consultar, modificar y dar de baja planes con nombre, rango de edad inclusive y descripción de la prestación; cada plan SHALL incluir siempre las dos alternativas, parcela y cremación, sin elegir una al crearlo. SHALL poder gestionar beneficios médicos y descuentos de farmacia y enfermería.

#### Scenario: Consultar archivos sin alterar el catálogo vigente
- **WHEN** un operador consulta `GET /api/plans?active=false`
- **THEN** recibe los planes archivados, ordenados por nombre, y `GET /api/plans` sin filtro continúa mostrando sólo los activos

#### Scenario: Alta de plan
- **WHEN** el Administrador registra un plan con rango de edad válido, descripción de la cobertura y beneficios
- **THEN** el plan queda disponible para grupos familiares con ambas alternativas funerarias incluidas

### Requirement: Historial de tarifas
Cada plan SHALL registrar una cuota mensual y un monto fijo por adherente con vigencia desde el primer día de un mes; SHALL conservar las tarifas anteriores para consulta. Los ajustes posteriores SHALL respetar un intervalo mínimo de seis meses entre fechas de vigencia. El Administrador SHALL poder cargar el ajuste cualquier día, y la nueva tarifa SHALL aplicarse al plan compartido por todos los grupos desde el mes indicado.

#### Scenario: Actualización semestral
- **WHEN** el Administrador registra una tarifa con vigencia al menos seis meses después de la anterior
- **THEN** se conserva la anterior y se utiliza la nueva desde su fecha de vigencia

#### Scenario: Cambio prematuro
- **WHEN** se intenta registrar otra tarifa con vigencia anterior a los seis meses
- **THEN** el sistema rechaza el cambio

#### Scenario: Vigencia a mitad de mes
- **WHEN** se intenta registrar una tarifa con inicio el día 15
- **THEN** el sistema la rechaza porque sólo admite vigencias desde el día 1

#### Scenario: Carga en cualquier día
- **WHEN** el Administrador registra un ajuste un día intermedio con vigencia desde el primer día de un mes
- **THEN** la operación se admite siempre que respete la separación semestral
