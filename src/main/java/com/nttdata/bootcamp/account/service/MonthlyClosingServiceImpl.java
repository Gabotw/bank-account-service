package com.nttdata.bootcamp.account.service;

import com.nttdata.bootcamp.account.dto.AccountClosingResult;
import com.nttdata.bootcamp.account.event.AccountEventPublisher;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.Transaction;
import com.nttdata.bootcamp.account.model.TransactionType;
import com.nttdata.bootcamp.account.repository.AccountRepository;
import com.nttdata.bootcamp.account.repository.TransactionRepository;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Cierre mensual de cuentas.
 *
 * <ul>
 *   <li>Cobra la comisión de mantenimiento configurada (cuenta corriente; la PYME tiene 0).
 *   <li>Calcula el promedio diario del mes de las cuentas de ahorro VIP y verifica el mínimo.
 * </ul>
 *
 * <p>Es idempotente: cada cuenta guarda el último periodo cerrado y no se procesa dos veces.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MonthlyClosingServiceImpl implements MonthlyClosingService {

  private final AccountRepository accountRepository;
  private final TransactionRepository transactionRepository;
  private final AccountEventPublisher eventPublisher;
  private final Clock clock;

  @Override
  public Flowable<AccountClosingResult> close(String period) {
    YearMonth month;
    try {
      month = Optional.ofNullable(period)
          .map(YearMonth::parse)
          .orElseGet(() -> YearMonth.now(clock).minusMonths(1));
    } catch (DateTimeParseException ex) {
      return Flowable.error(new BusinessRuleException("El periodo debe tener el formato yyyy-MM"));
    }
    if (month.isAfter(YearMonth.now(clock))) {
      return Flowable.error(new BusinessRuleException("No se puede cerrar un periodo futuro"));
    }
    String key = month.toString();
    log.info("Iniciando cierre mensual del periodo {}", key);
    return accountRepository
        .findAll()
        .filter(account -> !key.equals(account.getLastClosingPeriod()))
        .filter(account -> openedUntil(account, month))
        .concatMapSingle(account -> closeAccount(account, month))
        .doOnComplete(() -> log.info("Cierre mensual {} terminado", key));
  }

  private Single<AccountClosingResult> closeAccount(Account account, YearMonth month) {
    return transactionRepository
        .findByAccountIdOrderByCreatedAtDesc(account.getId())
        .toList()
        .flatMap(
            transactions -> {
              BigDecimal average =
                  isVip(account) ? dailyAverage(transactions, account, month) : null;
              BigDecimal fee = chargeableFee(account);
              account.setLastClosingPeriod(month.toString());
              account.setBalance(account.getBalance().subtract(fee));
              Completable feeMovement =
                  fee.signum() > 0
                      ? transactionRepository.save(feeTransaction(account, fee, month))
                          .ignoreElement()
                      : Completable.complete();
              return feeMovement
                  .andThen(Single.defer(() -> accountRepository.save(account)))
                  .flatMap(
                      saved ->
                          (fee.signum() > 0
                                  ? eventPublisher.publishSnapshot(saved, false)
                                  : Completable.complete())
                              .andThen(Single.just(toResult(saved, month, fee, average))));
            });
  }

  /** Solo se cobra lo que haya en la cuenta: el saldo nunca queda negativo. */
  private static BigDecimal chargeableFee(Account account) {
    BigDecimal fee = Optional.ofNullable(account.getMaintenanceFee()).orElse(BigDecimal.ZERO);
    return fee.min(account.getBalance().max(BigDecimal.ZERO));
  }

  private static boolean isVip(Account account) {
    return account.getMinimumDailyAverage() != null
        && account.getMinimumDailyAverage().signum() > 0;
  }

  private boolean openedUntil(Account account, YearMonth month) {
    return account.getCreatedAt() == null
        || !account.getCreatedAt().toLocalDate().isAfter(month.atEndOfMonth());
  }

  /**
   * Promedio diario del mes: saldo al final de cada día (desde la apertura o el día 1) dividido
   * entre los días contados. Usa el saldo resultante (balanceAfter) de cada movimiento.
   */
  BigDecimal dailyAverage(List<Transaction> transactions, Account account, YearMonth month) {
    LocalDate today = LocalDate.now(clock);
    LocalDate from = Optional.ofNullable(account.getCreatedAt())
        .map(LocalDateTime::toLocalDate)
        .filter(created -> created.isAfter(month.atDay(1)))
        .orElse(month.atDay(1));
    LocalDate to = month.atEndOfMonth().isAfter(today) ? today : month.atEndOfMonth();
    List<Transaction> ordered = transactions.stream()
        .sorted(Comparator.comparing(Transaction::getCreatedAt))
        .toList();
    long days = ChronoUnit.DAYS.between(from, to) + 1;
    BigDecimal total = Stream.iterate(from, day -> !day.isAfter(to), day -> day.plusDays(1))
        .map(day -> endOfDayBalance(ordered, day))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
    return total.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);
  }

  private static BigDecimal endOfDayBalance(List<Transaction> ordered, LocalDate day) {
    return ordered.stream()
        .filter(t -> !t.getCreatedAt().toLocalDate().isAfter(day))
        .reduce((first, second) -> second)
        .map(Transaction::getBalanceAfter)
        .orElse(BigDecimal.ZERO);
  }

  private Transaction feeTransaction(Account account, BigDecimal fee, YearMonth month) {
    return Transaction.builder()
        .accountId(account.getId())
        .type(TransactionType.MAINTENANCE_FEE)
        .amount(fee)
        .commission(BigDecimal.ZERO)
        .balanceAfter(account.getBalance())
        .description("Comisión de mantenimiento " + month)
        .createdAt(LocalDateTime.now(clock))
        .build();
  }

  private AccountClosingResult toResult(
      Account account, YearMonth month, BigDecimal fee, BigDecimal average) {
    Boolean met = null;
    if (average != null) {
      met = average.compareTo(account.getMinimumDailyAverage()) >= 0;
      if (!met) {
        log.warn("Cuenta VIP {} no cumplió el promedio diario mínimo en {}: {} < {}",
            account.getAccountNumber(), month, average, account.getMinimumDailyAverage());
      }
    }
    return new AccountClosingResult(account.getId(), account.getAccountNumber(),
        account.getAccountType(), month.toString(), fee, account.getBalance(), average,
        average == null ? null : account.getMinimumDailyAverage(), met);
  }
}
