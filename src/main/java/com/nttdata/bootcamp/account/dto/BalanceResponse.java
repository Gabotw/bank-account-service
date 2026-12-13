package com.nttdata.bootcamp.account.dto;

import com.nttdata.bootcamp.account.model.AccountType;
import java.math.BigDecimal;

/**
 * Saldo disponible de una cuenta.
 *
 * @param accountNumber número de cuenta
 * @param accountType tipo de cuenta
 * @param availableBalance saldo disponible
 */
public record BalanceResponse(
    String accountNumber, AccountType accountType, BigDecimal availableBalance) {}
