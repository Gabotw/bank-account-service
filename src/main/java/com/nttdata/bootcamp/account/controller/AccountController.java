package com.nttdata.bootcamp.account.controller;

import com.nttdata.bootcamp.account.dto.AccountRequest;
import com.nttdata.bootcamp.account.dto.AccountResponse;
import com.nttdata.bootcamp.account.dto.AccountUpdateRequest;
import com.nttdata.bootcamp.account.dto.AmountRequest;
import com.nttdata.bootcamp.account.dto.BalanceResponse;
import com.nttdata.bootcamp.account.dto.TransactionResponse;
import com.nttdata.bootcamp.account.service.AccountService;
import com.nttdata.bootcamp.account.service.MovementService;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints REST reactivos (RxJava) de cuentas bancarias. */
@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

  private final AccountService accountService;
  private final MovementService movementService;

  /** Lista todas las cuentas. */
  @GetMapping
  public Flowable<AccountResponse> findAll() {
    return accountService.findAll();
  }

  /** Obtiene una cuenta por id. */
  @GetMapping("/{id}")
  public Single<AccountResponse> findById(@PathVariable String id) {
    return accountService.findById(id);
  }

  /** Obtiene una cuenta por número. */
  @GetMapping("/number/{accountNumber}")
  public Single<AccountResponse> findByNumber(@PathVariable String accountNumber) {
    return accountService.findByAccountNumber(accountNumber);
  }

  /** Lista las cuentas de un cliente. */
  @GetMapping("/customer/{customerId}")
  public Flowable<AccountResponse> findByCustomer(@PathVariable String customerId) {
    return accountService.findByCustomer(customerId);
  }

  /** Abre una cuenta. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Single<AccountResponse> create(@Valid @RequestBody AccountRequest request) {
    return accountService.create(request);
  }

  /** Actualiza titulares y firmantes. */
  @PutMapping("/{id}")
  public Single<AccountResponse> update(
      @PathVariable String id, @RequestBody AccountUpdateRequest request) {
    return accountService.update(id, request);
  }

  /** Cierra una cuenta sin saldo. */
  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public Completable delete(@PathVariable String id) {
    return accountService.delete(id);
  }

  /** Consulta el saldo disponible. */
  @GetMapping("/{id}/balance")
  public Single<BalanceResponse> balance(@PathVariable String id) {
    return accountService.getBalance(id);
  }

  /** Movimientos de la cuenta. */
  @GetMapping("/{id}/transactions")
  public Flowable<TransactionResponse> transactions(@PathVariable String id) {
    return movementService.findByAccount(id);
  }

  /** Registra un depósito. */
  @PostMapping("/{id}/deposits")
  @ResponseStatus(HttpStatus.CREATED)
  public Single<TransactionResponse> deposit(
      @PathVariable String id, @Valid @RequestBody AmountRequest request) {
    return movementService.deposit(id, request.getAmount());
  }

  /** Registra un retiro. */
  @PostMapping("/{id}/withdrawals")
  @ResponseStatus(HttpStatus.CREATED)
  public Single<TransactionResponse> withdraw(
      @PathVariable String id, @Valid @RequestBody AmountRequest request) {
    return movementService.withdraw(id, request.getAmount());
  }
}
