package com.nttdata.bootcamp.account.model;

/** Tipos de movimiento de una cuenta. */
public enum TransactionType {
  OPENING,
  DEPOSIT,
  WITHDRAWAL,
  TRANSFER_IN,
  TRANSFER_OUT,
  MAINTENANCE_FEE
}
