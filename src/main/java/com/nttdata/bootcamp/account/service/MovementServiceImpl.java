package com.nttdata.bootcamp.account.service;

import com.nttdata.bootcamp.account.dto.TransactionResponse;
import com.nttdata.bootcamp.account.dto.TransferRequest;
import com.nttdata.bootcamp.account.dto.TransferResponse;
import com.nttdata.bootcamp.account.event.AccountEventPublisher;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.account.mapper.AccountMapper;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.Transaction;
import com.nttdata.bootcamp.account.model.TransactionType;
import com.nttdata.bootcamp.account.policy.AccountPolicyFactory;
import com.nttdata.bootcamp.account.repository.AccountRepository;
import com.nttdata.bootcamp.account.repository.TransactionRepository;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Implementación reactiva (RxJava 3) de los movimientos de cuentas. */
@Slf4j
@Service
@RequiredArgsConstructor
public class MovementServiceImpl implements MovementService {

  /** Movimientos que cuentan para el límite mensual y las transacciones libres de comisión. */
  private static final Set<TransactionType> COUNTED_TYPES =
      EnumSet.of(
          TransactionType.DEPOSIT,
          TransactionType.WITHDRAWAL,
          TransactionType.TRANSFER_IN,
          TransactionType.TRANSFER_OUT);

  private static final Set<TransactionType> DEBIT_TYPES =
      EnumSet.of(TransactionType.WITHDRAWAL, TransactionType.TRANSFER_OUT);

  private final AccountRepository accountRepository;
  private final TransactionRepository transactionRepository;
  private final AccountPolicyFactory policyFactory;
  private final Clock clock;
  private final AccountEventPublisher eventPublisher;

  @Override
  public Single<TransactionResponse> deposit(String accountId, BigDecimal amount) {
    return findAccount(accountId)
        .flatMap(account -> applyMovement(account, TransactionType.DEPOSIT, amount, null))
        .map(AccountMapper::toResponse);
  }

  @Override
  public Single<TransactionResponse> withdraw(String accountId, BigDecimal amount) {
    return findAccount(accountId)
        .flatMap(account -> applyMovement(account, TransactionType.WITHDRAWAL, amount, null))
        .map(AccountMapper::toResponse);
  }

  @Override
  public Single<TransferResponse> transfer(TransferRequest request) {
    if (request.getSourceAccountNumber().equals(request.getTargetAccountNumber())) {
      return Single.error(new BusinessRuleException("La cuenta de origen y destino son la misma"));
    }
    return Single.zip(
            findByNumber(request.getSourceAccountNumber()),
            findByNumber(request.getTargetAccountNumber()),
            AccountPair::new)
        .flatMap(pair -> executeTransfer(pair, request.getAmount()));
  }

  @Override
  public Flowable<TransactionResponse> findByAccount(String accountId) {
    return findAccount(accountId)
        .flatMapPublisher(
            account -> transactionRepository.findByAccountIdOrderByCreatedAtDesc(account.getId()))
        .map(AccountMapper::toResponse);
  }

  @Override
  public Flowable<TransactionResponse> findAll() {
    return transactionRepository.findAll().map(AccountMapper::toResponse);
  }

  @Override
  public Single<TransactionResponse> findById(String id) {
    return transactionRepository
        .findById(id)
        .switchIfEmpty(Single.error(new ResourceNotFoundException("No existe el movimiento " + id)))
        .map(AccountMapper::toResponse);
  }

  private Single<TransferResponse> executeTransfer(AccountPair pair, BigDecimal amount) {
    Account source = pair.source();
    Account target = pair.target();
    String transferType = isOwnTransfer(source, target) ? "OWN" : "THIRD_PARTY";
    return applyMovement(source, TransactionType.TRANSFER_OUT, amount, target.getAccountNumber())
        .flatMap(
            out ->
                applyMovement(target, TransactionType.TRANSFER_IN, amount,
                        source.getAccountNumber())
                    .map(
                        in ->
                            new TransferResponse(
                                source.getAccountNumber(),
                                target.getAccountNumber(),
                                amount,
                                out.getCommission(),
                                transferType,
                                out.getCreatedAt())))
        .doOnSuccess(
            r -> log.info("Transferencia {} de {} a {} por {}", transferType,
                r.sourceAccountNumber(), r.targetAccountNumber(), amount));
  }

  /** Es transferencia propia si el dueño de la cuenta destino también es titular del origen. */
  private boolean isOwnTransfer(Account source, Account target) {
    return source.getCustomerId().equals(target.getCustomerId())
        || (target.getHolders() != null && target.getHolders().contains(source.getCustomerId()));
  }

  /**
   * Aplica un movimiento: valida las reglas del producto, calcula la comisión (si se superó el
   * número de transacciones libres), actualiza el saldo y registra el movimiento.
   */
  private Single<Transaction> applyMovement(
      Account account, TransactionType type, BigDecimal amount, String counterpart) {
    LocalDate today = LocalDate.now(clock);
    return countMovementsInMonth(account.getId(), today)
        .map(count -> buildTransaction(account, type, amount, counterpart, count, today))
        .flatMap(
            tx ->
                accountRepository
                    .save(account)
                    .flatMap(
                        saved ->
                            eventPublisher
                                .publishSnapshot(saved, false)
                                .andThen(transactionRepository.save(tx))));
  }

  private Transaction buildTransaction(
      Account account, TransactionType type, BigDecimal amount, String counterpart, long count,
      LocalDate today) {
    policyFactory.get(account.getAccountType()).validateMovement(account, count, today);
    BigDecimal commission = commissionFor(account, type, count);
    BigDecimal newBalance =
        DEBIT_TYPES.contains(type)
            ? account.getBalance().subtract(amount).subtract(commission)
            : account.getBalance().add(amount).subtract(commission);
    if (newBalance.signum() < 0) {
      throw new BusinessRuleException("Saldo insuficiente para la operación y su comisión");
    }
    account.setBalance(newBalance);
    return Transaction.builder()
        .accountId(account.getId())
        .type(type)
        .amount(amount)
        .commission(commission)
        .balanceAfter(newBalance)
        .counterpartAccountNumber(counterpart)
        .createdAt(LocalDateTime.now(clock))
        .build();
  }

  /** Se cobra comisión cuando se supera el número de transacciones libres del mes. */
  private BigDecimal commissionFor(Account account, TransactionType type, long count) {
    boolean chargeable = type != TransactionType.TRANSFER_IN;
    boolean exceeded = count >= account.getFreeTransactions();
    return chargeable && exceeded ? account.getTransactionFee() : BigDecimal.ZERO;
  }

  private Single<Long> countMovementsInMonth(String accountId, LocalDate today) {
    LocalDateTime from = today.withDayOfMonth(1).atStartOfDay().minusNanos(1);
    LocalDateTime to = today.withDayOfMonth(1).plusMonths(1).atStartOfDay();
    return transactionRepository.countByAccountIdAndTypeInAndCreatedAtBetween(
        accountId, COUNTED_TYPES, from, to);
  }

  private Single<Account> findAccount(String id) {
    return accountRepository
        .findById(id)
        .switchIfEmpty(Single.error(new ResourceNotFoundException("No existe la cuenta " + id)));
  }

  private Single<Account> findByNumber(String accountNumber) {
    return accountRepository
        .findByAccountNumber(accountNumber)
        .switchIfEmpty(
            Single.error(new ResourceNotFoundException("No existe la cuenta " + accountNumber)));
  }

  /** Par origen/destino de una transferencia. */
  private record AccountPair(Account source, Account target) {}
}
