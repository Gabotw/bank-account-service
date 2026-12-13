package com.nttdata.bootcamp.account.service;

import com.nttdata.bootcamp.account.client.CreditClient;
import com.nttdata.bootcamp.account.client.CreditSummary;
import com.nttdata.bootcamp.account.client.CustomerClient;
import com.nttdata.bootcamp.account.client.CustomerInfo;
import com.nttdata.bootcamp.account.config.AccountProperties;
import com.nttdata.bootcamp.account.config.AccountProperties.ProductSettings;
import com.nttdata.bootcamp.account.dto.AccountRequest;
import com.nttdata.bootcamp.account.dto.AccountResponse;
import com.nttdata.bootcamp.account.dto.AccountUpdateRequest;
import com.nttdata.bootcamp.account.dto.BalanceResponse;
import com.nttdata.bootcamp.account.event.AccountEventPublisher;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.account.mapper.AccountMapper;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.Transaction;
import com.nttdata.bootcamp.account.model.TransactionType;
import com.nttdata.bootcamp.account.policy.AccountPolicy;
import com.nttdata.bootcamp.account.policy.AccountPolicyFactory;
import com.nttdata.bootcamp.account.repository.AccountRepository;
import com.nttdata.bootcamp.account.repository.TransactionRepository;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Implementación reactiva (RxJava 3) de la gestión de cuentas. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

  private final AccountRepository accountRepository;
  private final TransactionRepository transactionRepository;
  private final CustomerClient customerClient;
  private final CreditClient creditClient;
  private final AccountPolicyFactory policyFactory;
  private final AccountProperties properties;
  private final AccountNumberGenerator numberGenerator;
  private final Clock clock;
  private final AccountEventPublisher eventPublisher;

  @Override
  public Flowable<AccountResponse> findAll() {
    return accountRepository.findAll().map(AccountMapper::toResponse);
  }

  @Override
  public Single<AccountResponse> findById(String id) {
    return findEntity(id).map(AccountMapper::toResponse);
  }

  @Override
  public Single<AccountResponse> findByAccountNumber(String accountNumber) {
    return accountRepository
        .findByAccountNumber(accountNumber)
        .switchIfEmpty(
            Single.error(new ResourceNotFoundException("No existe la cuenta " + accountNumber)))
        .map(AccountMapper::toResponse);
  }

  @Override
  public Flowable<AccountResponse> findByCustomer(String customerId) {
    return accountRepository.findByCustomerId(customerId).map(AccountMapper::toResponse);
  }

  @Override
  public Single<AccountResponse> create(AccountRequest request) {
    AccountPolicy policy = policyFactory.get(request.getAccountType());
    return customerClient
        .findById(request.getCustomerId())
        .flatMap(customer -> verifyCreditConditions(customer, policy))
        .flatMap(
            customer ->
                accountRepository
                    .findByCustomerId(customer.id())
                    .toList()
                    .map(accounts -> buildAccount(request, customer, accounts, policy)))
        .flatMap(accountRepository::save)
        .flatMap(saved -> registerOpening(saved).andThen(Single.just(saved)))
        .flatMap(saved -> eventPublisher.publishSnapshot(saved, false).andThen(Single.just(saved)))
        .doOnSuccess(
            a -> log.info("Cuenta abierta {} tipo={} cliente={}", a.getAccountNumber(),
                a.getAccountType(), a.getCustomerId()))
        .map(AccountMapper::toResponse);
  }

  @Override
  public Single<AccountResponse> update(String id, AccountUpdateRequest request) {
    return findEntity(id)
        .map(
            account -> {
              account.setHolders(withOwner(account.getCustomerId(), request.getHolders()));
              account.setSigners(Optional.ofNullable(request.getSigners()).orElse(List.of()));
              return account;
            })
        .flatMap(accountRepository::save)
        .flatMap(saved -> eventPublisher.publishSnapshot(saved, false).andThen(Single.just(saved)))
        .doOnSuccess(a -> log.info("Cuenta actualizada {}", a.getAccountNumber()))
        .map(AccountMapper::toResponse);
  }

  @Override
  public Completable delete(String id) {
    return findEntity(id)
        .flatMapCompletable(
            account ->
                account.getBalance().signum() == 0
                    ? accountRepository
                        .delete(account)
                        .andThen(Completable.defer(
                            () -> eventPublisher.publishSnapshot(account, true)))
                    : Completable.error(
                        new BusinessRuleException("No se puede cerrar una cuenta con saldo")))
        .doOnComplete(() -> log.info("Cuenta cerrada id={}", id));
  }

  @Override
  public Single<BalanceResponse> getBalance(String id) {
    return findEntity(id)
        .map(a -> new BalanceResponse(a.getAccountNumber(), a.getAccountType(), a.getBalance()));
  }

  private Single<Account> findEntity(String id) {
    return accountRepository
        .findById(id)
        .switchIfEmpty(Single.error(new ResourceNotFoundException("No existe la cuenta " + id)));
  }

  /** Deuda vencida (Parte III) y tarjeta de crédito obligatoria para VIP / PYME (Parte II). */
  private Single<CustomerInfo> verifyCreditConditions(CustomerInfo customer, AccountPolicy policy) {
    return creditClient
        .getSummary(customer.id())
        .map(summary -> validateCreditSummary(customer, policy, summary));
  }

  private CustomerInfo validateCreditSummary(
      CustomerInfo customer, AccountPolicy policy, CreditSummary summary) {
    if (summary.hasOverdueDebt()) {
      throw new BusinessRuleException(
          "El cliente tiene una deuda vencida y no puede adquirir nuevos productos");
    }
    if (policy.requiresCreditCard(customer) && !summary.hasCreditCard()) {
      throw new BusinessRuleException(
          "El perfil " + customer.profile() + " requiere tener una tarjeta de crédito del banco");
    }
    return customer;
  }

  private Account buildAccount(
      AccountRequest request, CustomerInfo customer, List<Account> accounts, AccountPolicy policy) {
    policy.validateOpening(customer, accounts);
    ProductSettings settings = properties.settingsFor(request.getAccountType());
    if (request.getOpeningAmount().compareTo(settings.getMinimumOpeningAmount()) < 0) {
      throw new BusinessRuleException(
          "El monto mínimo de apertura es " + settings.getMinimumOpeningAmount());
    }
    Account account =
        Account.builder()
            .accountNumber(numberGenerator.next())
            .customerId(customer.id())
            .customerType(customer.type())
            .customerProfile(customer.profile())
            .accountType(request.getAccountType())
            .holders(withOwner(customer.id(), request.getHolders()))
            .signers(Optional.ofNullable(request.getSigners()).orElse(List.of()))
            .balance(request.getOpeningAmount())
            .maintenanceFee(settings.getMaintenanceFee())
            .monthlyMovementLimit(settings.getMonthlyMovementLimit())
            .freeTransactions(settings.getFreeTransactions())
            .transactionFee(settings.getTransactionFee())
            .operationDay(settings.getOperationDay())
            .createdAt(LocalDateTime.now(clock))
            .build();
    policy.applyProfileConditions(account, customer);
    return account;
  }

  /** El dueño siempre es titular; se agregan los titulares adicionales sin repetir. */
  private List<String> withOwner(String ownerId, List<String> holders) {
    return Stream.concat(
            Stream.of(ownerId), Optional.ofNullable(holders).orElse(List.of()).stream())
        .distinct()
        .toList();
  }

  /** Registra el monto de apertura como primer movimiento (no cuenta para límites). */
  private Completable registerOpening(Account account) {
    if (account.getBalance().signum() == 0) {
      return Completable.complete();
    }
    Transaction opening =
        Transaction.builder()
            .accountId(account.getId())
            .type(TransactionType.OPENING)
            .amount(account.getBalance())
            .commission(BigDecimal.ZERO)
            .balanceAfter(account.getBalance())
            .description("Monto de apertura")
            .createdAt(account.getCreatedAt())
            .build();
    return transactionRepository.save(opening).ignoreElement();
  }
}
