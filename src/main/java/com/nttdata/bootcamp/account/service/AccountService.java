package com.nttdata.bootcamp.account.service;

import com.nttdata.bootcamp.account.dto.AccountRequest;
import com.nttdata.bootcamp.account.dto.AccountResponse;
import com.nttdata.bootcamp.account.dto.AccountUpdateRequest;
import com.nttdata.bootcamp.account.dto.BalanceResponse;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

/** Operaciones de negocio sobre cuentas bancarias. */
public interface AccountService {

  /** Lista todas las cuentas. */
  Flowable<AccountResponse> findAll();

  /** Obtiene una cuenta por id. */
  Single<AccountResponse> findById(String id);

  /** Obtiene una cuenta por número. */
  Single<AccountResponse> findByAccountNumber(String accountNumber);

  /** Lista las cuentas de un cliente. */
  Flowable<AccountResponse> findByCustomer(String customerId);

  /** Abre una cuenta validando las reglas del producto y del cliente. */
  Single<AccountResponse> create(AccountRequest request);

  /** Actualiza titulares y firmantes. */
  Single<AccountResponse> update(String id, AccountUpdateRequest request);

  /** Cierra (elimina) una cuenta sin saldo. */
  Completable delete(String id);

  /** Consulta el saldo disponible. */
  Single<BalanceResponse> getBalance(String id);
}
