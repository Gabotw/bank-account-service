package com.nttdata.bootcamp.account.dto;

import com.nttdata.bootcamp.account.model.AccountType;
import java.math.BigDecimal;

/**
 * Reporte general de un producto pasivo en un intervalo de fechas.
 *
 * @param product tipo de cuenta
 * @param accountsOpened cuentas abiertas en el intervalo
 * @param transactions cantidad de movimientos
 * @param totalCredits total ingresado (depósitos y transferencias recibidas)
 * @param totalDebits total retirado (retiros y transferencias enviadas)
 * @param totalCommissions comisiones cobradas
 */
public record ProductReport(
    AccountType product,
    long accountsOpened,
    long transactions,
    BigDecimal totalCredits,
    BigDecimal totalDebits,
    BigDecimal totalCommissions) {}
