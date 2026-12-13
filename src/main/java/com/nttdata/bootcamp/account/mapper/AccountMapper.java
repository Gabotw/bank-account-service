package com.nttdata.bootcamp.account.mapper;

import com.nttdata.bootcamp.account.dto.AccountResponse;
import com.nttdata.bootcamp.account.dto.TransactionResponse;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.Transaction;

/** Convierte entidades en respuestas de la API. */
public final class AccountMapper {

  private AccountMapper() {}

  /** Convierte una cuenta en su respuesta. */
  public static AccountResponse toResponse(Account account) {
    return AccountResponse.builder()
        .id(account.getId())
        .accountNumber(account.getAccountNumber())
        .customerId(account.getCustomerId())
        .accountType(account.getAccountType())
        .holders(account.getHolders())
        .signers(account.getSigners())
        .balance(account.getBalance())
        .maintenanceFee(account.getMaintenanceFee())
        .monthlyMovementLimit(account.getMonthlyMovementLimit())
        .freeTransactions(account.getFreeTransactions())
        .transactionFee(account.getTransactionFee())
        .operationDay(account.getOperationDay())
        .minimumDailyAverage(account.getMinimumDailyAverage())
        .createdAt(account.getCreatedAt())
        .build();
  }

  /** Convierte un movimiento en su respuesta. */
  public static TransactionResponse toResponse(Transaction tx) {
    return TransactionResponse.builder()
        .id(tx.getId())
        .accountId(tx.getAccountId())
        .type(tx.getType())
        .amount(tx.getAmount())
        .commission(tx.getCommission())
        .balanceAfter(tx.getBalanceAfter())
        .counterpartAccountNumber(tx.getCounterpartAccountNumber())
        .description(tx.getDescription())
        .createdAt(tx.getCreatedAt())
        .build();
  }
}
