# account-service

Cuentas bancarias (productos pasivos) con **Spring WebFlux + RxJava 3 + MongoDB** (base `account_db`).

## Reglas de negocio
| Regla | Dónde |
|---|---|
| Ahorro: sin comisión de mantenimiento, límite de movimientos mensuales | `SavingsPolicy` |
| Corriente: comisión de mantenimiento, sin límite | `CheckingPolicy` |
| Plazo fijo: un solo movimiento al mes, en un día específico | `FixedTermPolicy` |
| Personal: máx. 1 ahorro, 1 corriente y N plazo fijo | Policies |
| Empresarial: solo cuentas corrientes (varias), con titulares y firmantes | Policies + servicio |
| Monto mínimo de apertura (puede ser 0) | `AccountServiceImpl` |
| VIP: ahorro con promedio diario mínimo; requiere tarjeta de crédito | `SavingsPolicy` + `credit-service` |
| PYME: corriente sin comisión de mantenimiento; requiere tarjeta de crédito | `CheckingPolicy` + `credit-service` |
| Transacciones libres de comisión; luego se cobra comisión por transacción | `MovementServiceImpl` |
| No se abren productos con deuda vencida (Parte III) | `credit-service` |

Las condiciones de cada producto (comisiones, límites, día de operación) están **externalizadas** en el
`config-server` (`account-service.yml`) y se copian a la cuenta al abrirla.

## Patrones de diseño
- **Strategy:** `AccountPolicy` con una implementación por tipo de cuenta.
- **Factory:** `AccountPolicyFactory` entrega la estrategia según el tipo.
- **Repository**, **DTO + Mapper**, **Circuit Breaker** (Resilience4j, timeout 2 s) y **Service Discovery** (Eureka + LoadBalancer).

## Endpoints
| Método | Ruta | Descripción |
|---|---|---|
| GET/POST | `/api/v1/accounts` | Listar / abrir cuenta |
| GET/PUT/DELETE | `/api/v1/accounts/{id}` | Obtener / titulares y firmantes / cerrar |
| GET | `/api/v1/accounts/number/{accountNumber}` | Por número |
| GET | `/api/v1/accounts/customer/{customerId}` | Cuentas de un cliente |
| GET | `/api/v1/accounts/{id}/balance` | Saldo disponible |
| GET | `/api/v1/accounts/{id}/transactions` | Movimientos |
| POST | `/api/v1/accounts/{id}/deposits` | Depósito |
| POST | `/api/v1/accounts/{id}/withdrawals` | Retiro |
| GET | `/api/v1/transactions`, `/api/v1/transactions/{id}` | Movimientos |
| POST | `/api/v1/transfers` | Transferencia propia o a terceros |
| GET | `/api/v1/reports/accounts/products?from=&to=` | Reporte por producto |

Contrato OpenAPI: `src/main/resources/openapi/account-api.yaml`

## Dependencias
Llama por REST (con circuit breaker) a:
- `customer-service`: `GET /api/v1/customers/{id}` (tipo y perfil del cliente)
- `credit-service`: `GET /api/v1/credits/customer/{customerId}/summary` (tarjeta de crédito y deuda vencida)

## Ejecutar
```bash
mvn spring-boot:run     # puerto 8082 (requiere config-server y eureka-server)
mvn clean verify        # tests + Jacoco + Checkstyle
```

## Cierre mensual
| Qué hace | Detalle |
|---|---|
| Comisión de mantenimiento | Cuenta corriente: S/ 15 (PYME: S/ 0). Se registra como movimiento `MAINTENANCE_FEE`; nunca deja saldo negativo |
| Promedio diario VIP | Calcula el saldo al final de cada día del mes y lo compara con el mínimo (`vip-minimum-daily-average`) |
| Idempotente | Cada cuenta guarda `lastClosingPeriod`: el mismo mes no se cobra dos veces |

- **Automático:** el día 1 de cada mes a la 01:00 (`account.closing.cron` en el config-server).
- **Manual (ADMIN):** `POST /api/v1/accounts/monthly-closing?period=2026-11` (sin `period` cierra el mes anterior).
