package com.nttdata.bootcamp.account.service;

import com.nttdata.bootcamp.account.dto.TransactionResponse;
import com.nttdata.bootcamp.account.dto.TransferRequest;
import com.nttdata.bootcamp.account.dto.TransferResponse;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;

/** Movimientos de cuentas: depósitos, retiros, transferencias y consultas. */
public interface MovementService {

  /** Registra un depósito. */
  Single<TransactionResponse> deposit(String accountId, BigDecimal amount);

  /** Registra un retiro. */
  Single<TransactionResponse> withdraw(String accountId, BigDecimal amount);

  /** Transfiere entre cuentas del banco (propias o de terceros). */
  Single<TransferResponse> transfer(TransferRequest request);

  /** Movimientos de una cuenta, del más reciente al más antiguo. */
  Flowable<TransactionResponse> findByAccount(String accountId);

  /** Lista todos los movimientos. */
  Flowable<TransactionResponse> findAll();

  /** Obtiene un movimiento por id. */
  Single<TransactionResponse> findById(String id);
}
