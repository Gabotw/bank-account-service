package com.nttdata.bootcamp.account.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.account.dto.ProductReport;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import com.nttdata.bootcamp.account.model.Transaction;
import com.nttdata.bootcamp.account.model.TransactionType;
import com.nttdata.bootcamp.account.repository.AccountRepository;
import com.nttdata.bootcamp.account.repository.TransactionRepository;
import com.nttdata.bootcamp.account.support.TestData;
import io.reactivex.rxjava3.core.Flowable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

  @Mock private AccountRepository accountRepository;
  @Mock private TransactionRepository transactionRepository;
  @InjectMocks private ReportServiceImpl service;

  private Transaction tx(String accountId, TransactionType type, String amount, String fee) {
    return Transaction.builder()
        .accountId(accountId)
        .type(type)
        .amount(new BigDecimal(amount))
        .commission(new BigDecimal(fee))
        .createdAt(LocalDateTime.of(2026, 12, 12, 10, 0))
        .build();
  }

  @Test
  void buildsReportPerProduct() {
    Account savings = TestData.account("1", "c1", AccountType.SAVINGS, "0");
    Account checking = TestData.account("2", "c2", AccountType.CHECKING, "0");
    checking.setCreatedAt(LocalDateTime.of(2026, 11, 1, 9, 0));
    when(accountRepository.findAll()).thenReturn(Flowable.just(savings, checking));
    when(transactionRepository.findByCreatedAtBetween(any(), any()))
        .thenReturn(
            Flowable.just(
                tx("1", TransactionType.OPENING, "100", "0"),
                tx("1", TransactionType.DEPOSIT, "50", "0"),
                tx("1", TransactionType.WITHDRAWAL, "20", "2"),
                tx("2", TransactionType.DEPOSIT, "30", "0"),
                tx("unknown", TransactionType.DEPOSIT, "999", "0")));

    service.productReport(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))
        .test()
        .assertValueCount(3)
        .assertValueAt(0, r -> isSavingsReport(r))
        .assertValueAt(1, r -> r.accountsOpened() == 0 && r.transactions() == 1)
        .assertValueAt(2, r -> r.transactions() == 0);
  }

  private boolean isSavingsReport(ProductReport r) {
    return r.product() == AccountType.SAVINGS
        && r.accountsOpened() == 1
        && r.transactions() == 3
        && r.totalCredits().compareTo(new BigDecimal("150")) == 0
        && r.totalDebits().compareTo(new BigDecimal("20")) == 0
        && r.totalCommissions().compareTo(new BigDecimal("2")) == 0;
  }

  @Test
  void rejectsInvertedDates() {
    service.productReport(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1))
        .test()
        .assertError(BusinessRuleException.class);
  }
}
