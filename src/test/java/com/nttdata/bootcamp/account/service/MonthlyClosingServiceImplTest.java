package com.nttdata.bootcamp.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.account.dto.AccountClosingResult;
import com.nttdata.bootcamp.account.event.AccountEventPublisher;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import com.nttdata.bootcamp.account.model.Transaction;
import com.nttdata.bootcamp.account.model.TransactionType;
import com.nttdata.bootcamp.account.repository.AccountRepository;
import com.nttdata.bootcamp.account.repository.TransactionRepository;
import com.nttdata.bootcamp.account.support.TestData;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MonthlyClosingServiceImplTest {

  @Mock private AccountRepository accountRepository;
  @Mock private TransactionRepository transactionRepository;
  @Mock private AccountEventPublisher eventPublisher;

  private MonthlyClosingServiceImpl service;

  @BeforeEach
  void setUp() {
    service = new MonthlyClosingServiceImpl(accountRepository, transactionRepository,
        eventPublisher, TestData.CLOCK);
    lenient().when(accountRepository.save(any(Account.class)))
        .thenAnswer(inv -> Single.just(inv.getArgument(0, Account.class)));
    lenient().when(transactionRepository.save(any(Transaction.class)))
        .thenAnswer(inv -> Single.just(inv.getArgument(0, Transaction.class)));
    lenient().when(transactionRepository.findByAccountIdOrderByCreatedAtDesc(anyString()))
        .thenReturn(Flowable.empty());
    lenient().when(eventPublisher.publishSnapshot(any(Account.class), anyBoolean()))
        .thenReturn(Completable.complete());
  }

  private static Account account(String id, AccountType type, String balance, LocalDateTime created) {
    Account account = TestData.account(id, "c1", type, balance);
    account.setCreatedAt(created);
    return account;
  }

  private static Transaction tx(String day, String balanceAfter) {
    return Transaction.builder().type(TransactionType.DEPOSIT)
        .createdAt(LocalDateTime.parse(day + "T12:00:00"))
        .balanceAfter(new BigDecimal(balanceAfter)).build();
  }

  @Test
  void chargesCheckingMaintenanceFeeForPreviousMonth() {
    Account checking = account("a1", AccountType.CHECKING, "100", LocalDateTime.of(2026, 10, 1, 9, 0));
    when(accountRepository.findAll()).thenReturn(Flowable.just(checking));

    List<AccountClosingResult> results = service.close(null).toList().blockingGet();

    assertThat(results).singleElement().satisfies(r -> {
      assertThat(r.period()).isEqualTo("2026-11");
      assertThat(r.maintenanceFeeCharged()).isEqualByComparingTo("15");
      assertThat(r.balance()).isEqualByComparingTo("85");
      assertThat(r.vipRequirementMet()).isNull();
    });
    ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
    verify(transactionRepository).save(captor.capture());
    assertThat(captor.getValue().getType()).isEqualTo(TransactionType.MAINTENANCE_FEE);
    assertThat(checking.getLastClosingPeriod()).isEqualTo("2026-11");
    verify(eventPublisher).publishSnapshot(checking, false);
  }

  @Test
  void feeNeverLeavesNegativeBalance() {
    Account checking = account("a1", AccountType.CHECKING, "10", LocalDateTime.of(2026, 10, 1, 9, 0));
    when(accountRepository.findAll()).thenReturn(Flowable.just(checking));

    service.close("2026-11").test()
        .assertValue(r -> r.maintenanceFeeCharged().compareTo(BigDecimal.TEN) == 0
            && r.balance().signum() == 0);
  }

  @Test
  void checksVipDailyAverageWithoutCharging() {
    Account vipOk = account("v1", AccountType.SAVINGS, "0", LocalDateTime.of(2026, 11, 11, 9, 0));
    vipOk.setMinimumDailyAverage(new BigDecimal("500"));
    Account vipLow = account("v2", AccountType.SAVINGS, "200", LocalDateTime.of(2026, 11, 11, 9, 0));
    vipLow.setMinimumDailyAverage(new BigDecimal("500"));
    when(accountRepository.findAll()).thenReturn(Flowable.just(vipOk, vipLow));
    // del 11 al 20: 1000; del 21 al 30: 0 -> promedio 500
    when(transactionRepository.findByAccountIdOrderByCreatedAtDesc("v1"))
        .thenReturn(Flowable.just(tx("2026-11-21", "0"), tx("2026-11-11", "1000")));
    when(transactionRepository.findByAccountIdOrderByCreatedAtDesc("v2"))
        .thenReturn(Flowable.just(tx("2026-11-11", "200")));

    List<AccountClosingResult> results = service.close("2026-11").toList().blockingGet();

    assertThat(results.get(0).dailyAverage()).isEqualByComparingTo("500");
    assertThat(results.get(0).vipRequirementMet()).isTrue();
    assertThat(results.get(1).dailyAverage()).isEqualByComparingTo("200");
    assertThat(results.get(1).vipRequirementMet()).isFalse();
    verify(transactionRepository, never()).save(any(Transaction.class));
    verify(eventPublisher, never()).publishSnapshot(any(Account.class), anyBoolean());
  }

  @Test
  void currentMonthAverageCountsUntilToday() {
    Account vip = account("v1", AccountType.SAVINGS, "600", LocalDateTime.of(2026, 12, 1, 9, 0));
    vip.setMinimumDailyAverage(new BigDecimal("500"));
    when(accountRepository.findAll()).thenReturn(Flowable.just(vip));
    when(transactionRepository.findByAccountIdOrderByCreatedAtDesc("v1"))
        .thenReturn(Flowable.just(tx("2026-12-01", "600")));

    service.close("2026-12").test()
        .assertValue(r -> r.dailyAverage().compareTo(new BigDecimal("600")) == 0);
  }

  @Test
  void skipsClosedOrNewAccountsAndValidatesPeriod() {
    Account closed = account("a1", AccountType.CHECKING, "100", LocalDateTime.of(2026, 10, 1, 9, 0));
    closed.setLastClosingPeriod("2026-11");
    Account opened = account("a2", AccountType.CHECKING, "100", LocalDateTime.of(2026, 12, 10, 9, 0));
    when(accountRepository.findAll()).thenReturn(Flowable.just(closed, opened));

    service.close("2026-11").test().assertNoValues().assertComplete();
    service.close("2027-01").test().assertError(BusinessRuleException.class);
    service.close("noviembre").test().assertError(BusinessRuleException.class);
  }
}
