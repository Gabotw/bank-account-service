package com.nttdata.bootcamp.account.dto;

import com.nttdata.bootcamp.account.model.AccountType;
import java.math.BigDecimal;

/**
 * Resultado del cierre mensual de una cuenta.
 *
 * @param accountId id de la cuenta
 * @param accountNumber número de la cuenta
 * @param accountType tipo de cuenta
 * @param period periodo cerrado (yyyy-MM)
 * @param maintenanceFeeCharged comisión de mantenimiento cobrada (0 si no aplica)
 * @param balance saldo después del cierre
 * @param dailyAverage promedio diario del mes (solo ahorro VIP)
 * @param minimumDailyAverage promedio diario mínimo exigido (solo ahorro VIP)
 * @param vipRequirementMet si cumplió el promedio mínimo (solo ahorro VIP)
 */
public record AccountClosingResult(
    String accountId,
    String accountNumber,
    AccountType accountType,
    String period,
    BigDecimal maintenanceFeeCharged,
    BigDecimal balance,
    BigDecimal dailyAverage,
    BigDecimal minimumDailyAverage,
    Boolean vipRequirementMet) {}
