# Spec Delta

## Purpose

Registrar cuotas mensuales y cobros manuales, incluidos pagos atrasados, sin duplicar períodos y con trazabilidad de los ajustes tarifarios.

## ADDED Requirements

### Requirement: Cuota del mes y ajuste de tarifa
El sistema SHALL generar una única cuota por grupo y mes con la tarifa vigente al primer día del mes más el cargo por cada adherente. Al actualizar la tarifa SHALL ajustar de inmediato las cuotas impagas o parciales de todos los grupos del plan desde el mes de vigencia, registrando importe anterior y nuevo; las cuotas ya pagadas SHALL permanecer históricas e inalteradas. Un ajuste SHALL poder disminuir una cuota abierta por debajo de pagos parciales previamente recibidos sin borrar esos pagos; la cuota resultante quedará pagada y no admitirá nuevos cobros.

#### Scenario: Diciembre
- **WHEN** se genera una cuota de diciembre para un grupo con adherentes
- **THEN** su período es 1 al 31 de diciembre y el importe incorpora todos los cargos por adherente

#### Scenario: Cuota duplicada
- **WHEN** se intenta generar por segunda vez la cuota del mismo grupo y mes
- **THEN** el sistema rechaza el duplicado

#### Scenario: Actualización con grupos que ya tienen cuotas
- **WHEN** se modifica la tarifa de un plan compartido por varios grupos y existen cuotas impagas en el mes de vigencia
- **THEN** se recalculan las cuotas de todos esos grupos y se conserva el historial del ajuste

#### Scenario: Tarifa inferior a pagos parciales
- **WHEN** una cuota abierta de 100 tiene 90 cobrados y una nueva tarifa reduce su importe a 80
- **THEN** se registra el ajuste a 80, se conservan los 90 cobrados y la cuota queda pagada sin saldo pendiente

### Requirement: Pago manual
El sistema SHALL registrar pagos manuales con importe, fecha y referencia, y MAY registrar un método (`EFECTIVO`, `TRANSFERENCIA`, `DEBITO`, `CREDITO`) sin exigirlo a clientes anteriores. Cada pago SHALL devolver el método registrado, o `null` para cobros históricos que no lo tengan. SHALL impedir que un nuevo pago supere el saldo vigente y SHALL mostrar saldo y estado. Un pago SHALL poder registrarse desde el primer día del mes facturado en adelante, incluidos meses posteriores. El método SHALL ser informativo; no implica procesamiento bancario.

#### Scenario: Pago dentro del mes
- **WHEN** un Cobrador carga un pago con fecha dentro del período y monto menor o igual al saldo
- **THEN** el saldo y estado se actualizan

#### Scenario: Pago atrasado
- **WHEN** un Cobrador registra en enero un pago de una cuota de diciembre
- **THEN** se acepta el cobro y se conserva la fecha efectiva de pago

#### Scenario: Método registrado sin alterar cobros anteriores
- **WHEN** se registra un nuevo pago con método Transferencia y referencia
- **THEN** el método y la referencia se conservan en el historial; los pagos anteriores sin método siguen visibles con método sin registrar

#### Scenario: Pago anterior al período
- **WHEN** se intenta cargar un pago anterior al primer día del mes facturado
- **THEN** el pago se rechaza
