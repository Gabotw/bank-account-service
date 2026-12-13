package com.nttdata.bootcamp.account.service;

import com.nttdata.bootcamp.account.dto.ProductReport;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import com.nttdata.bootcamp.account.model.Transaction;
import com.nttdata.bootcamp.account.model.TransactionType;
import com.nttdata.bootcamp.account.repository.AccountRepository;
import com.nttdata.bootcamp.account.repository.TransactionRepository;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Genera reportes combinando cuentas y movimientos con la API de Streams. */
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

  private static final Set<TransactionType> CREDIT_TYPES =
      EnumSet.of(TransactionType.OPENING, TransactionType.DEPOSIT, TransactionType.TRANSFER_IN);
  private static final Set<TransactionType> DEBIT_TYPES =
      EnumSet.of(TransactionType.WITHDRAWAL, TransactionType.TRANSFER_OUT);

  private final AccountRepository accountRepository;
  private final TransactionRepository transactionRepository;

  @Override
  public Flowable<ProductReport> productReport(LocalDate from, LocalDate to) {
    if (from.isAfter(to)) {
      return Flowable.error(new BusinessRuleException("La fecha inicial es posterior a la final"));
    }
    LocalDateTime start = from.atStartOfDay().minusNanos(1);
    LocalDateTime end = to.plusDays(1).atStartOfDay();
    return Single.zip(
            accountRepository.findAll().toList(),
            transactionRepository.findByCreatedAtBetween(start, end).toList(),
            (accounts, transactions) -> build(accounts, transactions, start, end))
        .flattenAsFlowable(reports -> reports);
  }

  private List<ProductReport> build(
      List<Account> accounts, List<Transaction> transactions, LocalDateTime start,
      LocalDateTime end) {
    Map<String, AccountType> typeByAccount =
        accounts.stream().collect(Collectors.toMap(Account::getId, Account::getAccountType));
    Map<AccountType, List<Transaction>> txByType =
        transactions.stream()
            .filter(tx -> typeByAccount.containsKey(tx.getAccountId()))
            .collect(Collectors.groupingBy(tx -> typeByAccount.get(tx.getAccountId())));
    Map<AccountType, Long> openedByType =
        accounts.stream()
            .filter(a -> a.getCreatedAt().isAfter(start) && a.getCreatedAt().isBefore(end))
            .collect(Collectors.groupingBy(Account::getAccountType, Collectors.counting()));
    return Arrays.stream(AccountType.values())
        .map(type -> toReport(type, openedByType.getOrDefault(type, 0L),
            txByType.getOrDefault(type, List.of())))
        .toList();
  }

  private ProductReport toReport(AccountType type, long opened, List<Transaction> txs) {
    return new ProductReport(
        type,
        opened,
        txs.size(),
        sum(txs, tx -> CREDIT_TYPES.contains(tx.getType()), Transaction::getAmount),
        sum(txs, tx -> DEBIT_TYPES.contains(tx.getType()), Transaction::getAmount),
        sum(txs, tx -> true, Transaction::getCommission));
  }

  private BigDecimal sum(
      List<Transaction> txs,
      java.util.function.Predicate<Transaction> filter,
      Function<Transaction, BigDecimal> value) {
    return txs.stream()
        .filter(filter)
        .map(value)
        .filter(v -> v != null)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }
}
