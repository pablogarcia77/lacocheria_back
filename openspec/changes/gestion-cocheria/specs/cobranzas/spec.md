# Spec Delta

## Purpose

Registrar cuotas mensuales y cobros manuales de cada grupo familiar sin duplicar períodos ni alterar importes históricos tras cambios tarifarios.

## ADDED Requirements

### Requirement: Cuota del mes
El sistema SHALL generar una única cuota por grupo y mes, con importe igual a la tarifa vigente del plan más un cargo fijo por cada adherente, conservando el importe calculado. La ventana de cobro del mes SHALL abarcar del día 1 al último día del mismo mes.

#### Scenario: Diciembre
- **WHEN** se genera una cuota de diciembre para un grupo con adherentes
- **THEN** su período es 1 al 31 de diciembre y el importe incorpora todos los cargos por adherente

#### Scenario: Cuota duplicada
- **WHEN** se intenta generar por segunda vez la cuota del mismo grupo y mes
- **THEN** el sistema rechaza el duplicado

### Requirement: Pago manual
El sistema SHALL registrar pagos manuales con importe, fecha y referencia, SHALL impedir sobrepagos y SHALL mostrar el saldo y estado de la cuota.

#### Scenario: Pago dentro del mes
- **WHEN** un Cobrador carga un pago con fecha dentro del período y monto menor o igual al saldo
- **THEN** el saldo y estado se actualizan sin modificar el importe original

#### Scenario: Pago fuera de período
- **WHEN** se intenta cargar un pago con fecha fuera del mes de la cuota
- **THEN** el pago se rechaza
