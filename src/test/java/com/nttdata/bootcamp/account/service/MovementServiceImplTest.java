package com.nttdata.bootcamp.account.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.account.dto.TransferRequest;
import com.nttdata.bootcamp.account.event.AccountEventPublisher;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import com.nttdata.bootcamp.account.model.Transaction;
import com.nttdata.bootcamp.account.model.TransactionType;
import com.nttdata.bootcamp.account.repository.AccountRepository;
import com.nttdata.bootcamp.account.repository.TransactionRepository;
import com.nttdata.bootcamp.account.support.TestData;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MovementServiceImplTest {

  @Mock private AccountRepository accountRepository;
  @Mock private TransactionRepository transactionRepository;
  @Mock private AccountEventPublisher eventPublisher;

  private MovementServiceImpl service;

  @BeforeEach
  void setUp() {
    service =
        new MovementServiceImpl(
            accountRepository,
            transactionRepository,
            TestData.policyFactory(TestData.properties()),
            TestData.CLOCK,
            eventPublisher);
    lenient()
        .when(eventPublisher.publishSnapshot(any(Account.class), org.mockito.ArgumentMatchers.anyBoolean()))
        .thenReturn(Completable.complete());
    lenient()
        .when(accountRepository.save(any(Account.class)))
        .thenAnswer(inv -> Single.just(inv.getArgument(0, Account.class)));
    lenient()
        .when(transactionRepository.save(any(Transaction.class)))
        .thenAnswer(inv -> Single.just(inv.getArgument(0, Transaction.class)));
  }

  private Account stubAccount(String id, String customer, AccountType type, String balance,
      long monthMovements) {
    Account account = TestData.account(id, customer, type, balance);
    lenient().when(accountRepository.findById(id)).thenReturn(Maybe.just(account));
    lenient()
        .when(accountRepository.findByAccountNumber(account.getAccountNumber()))
        .thenReturn(Maybe.just(account));
    lenient()
        .when(transactionRepository.countByAccountIdAndTypeInAndCreatedAtBetween(
            eq(id), any(), any(), any()))
        .thenReturn(Single.just(monthMovements));
    return account;
  }

  @Test
  void depositWithinFreeTransactionsHasNoCommission() {
    stubAccount("1", "c1", AccountType.SAVINGS, "100", 0);

    service.deposit("1", new BigDecimal("50"))
        .test()
        .assertValue(
            tx -> tx.getBalanceAfter().compareTo(new BigDecimal("150")) == 0
                && tx.getCommission().signum() == 0
                && tx.getType() == TransactionType.DEPOSIT);
  }

  @Test
  void withdrawalAfterFreeTransactionsChargesCommission() {
    stubAccount("1", "c1", AccountType.SAVINGS, "100", 10);

    service.withdraw("1", new BigDecimal("50"))
        .test()
        .assertValue(
            tx -> tx.getCommission().compareTo(new BigDecimal("2")) == 0
                && tx.getBalanceAfter().compareTo(new BigDecimal("48")) == 0);
  }

  @Test
  void withdrawalFailsWithInsufficientFunds() {
    stubAccount("1", "c1", AccountType.SAVINGS, "100", 0);

    service.withdraw("1", new BigDecimal("200")).test().assertError(BusinessRuleException.class);
  }

  @Test
  void savingsMonthlyLimitBlocksMovement() {
    stubAccount("1", "c1", AccountType.SAVINGS, "100", 20);

    service.deposit("1", BigDecimal.TEN).test().assertError(BusinessRuleException.class);
  }

  @Test
  void fixedTermAllowsOneMovementOnOperationDay() {
    stubAccount("1", "c1", AccountType.FIXED_TERM, "1000", 0);
    stubAccount("2", "c1", AccountType.FIXED_TERM, "1000", 1);

    service.withdraw("1", new BigDecimal("100")).test().assertComplete();
    service.withdraw("2", new BigDecimal("100")).test().assertError(BusinessRuleException.class);
  }

  @Test
  void movementOnMissingAccountFails() {
    when(accountRepository.findById("x")).thenReturn(Maybe.empty());

    service.deposit("x", BigDecimal.ONE).test().assertError(ResourceNotFoundException.class);
  }

  @Test
  void ownTransferMovesMoneyBetweenAccounts() {
    Account source = stubAccount("1", "c1", AccountType.SAVINGS, "300", 0);
    Account target = stubAccount("2", "c1", AccountType.CHECKING, "0", 0);

    service.transfer(new TransferRequest(source.getAccountNumber(), target.getAccountNumber(),
            new BigDecimal("100")))
        .test()
        .assertValue(r -> "OWN".equals(r.transferType()));
  }

  @Test
  void thirdPartyTransfer() {
    Account source = stubAccount("1", "c1", AccountType.CHECKING, "300", 0);
    Account target = stubAccount("2", "c2", AccountType.CHECKING, "0", 0);

    service.transfer(new TransferRequest(source.getAccountNumber(), target.getAccountNumber(),
            new BigDecimal("100")))
        .test()
        .assertValue(r -> "THIRD_PARTY".equals(r.transferType()));
  }

  @Test
  void transferToSharedAccountIsOwn() {
    Account source = stubAccount("1", "c1", AccountType.CHECKING, "300", 0);
    Account target = stubAccount("2", "b1", AccountType.CHECKING, "0", 0);
    target.setHolders(List.of("b1", "c1"));

    service.transfer(new TransferRequest(source.getAccountNumber(), target.getAccountNumber(),
            BigDecimal.TEN))
        .test()
        .assertValue(r -> "OWN".equals(r.transferType()));
  }

  @Test
  void transferToSameAccountFails() {
    service.transfer(new TransferRequest("A", "A", BigDecimal.TEN))
        .test()
        .assertError(BusinessRuleException.class);
  }

  @Test
  void transferToUnknownAccountFails() {
    Account source = stubAccount("1", "c1", AccountType.CHECKING, "300", 0);
    when(accountRepository.findByAccountNumber("999")).thenReturn(Maybe.empty());

    service.transfer(new TransferRequest(source.getAccountNumber(), "999", BigDecimal.TEN))
        .test()
        .assertError(ResourceNotFoundException.class);
  }

  @Test
  void queryOperations() {
    Transaction tx = Transaction.builder().id("t1").accountId("1").type(TransactionType.DEPOSIT)
        .amount(BigDecimal.ONE).build();
    stubAccount("1", "c1", AccountType.SAVINGS, "0", 0);
    when(transactionRepository.findByAccountIdOrderByCreatedAtDesc("1"))
        .thenReturn(Flowable.just(tx));
    when(transactionRepository.findAll()).thenReturn(Flowable.just(tx, tx));
    when(transactionRepository.findById("t1")).thenReturn(Maybe.just(tx));
    when(transactionRepository.findById("zz")).thenReturn(Maybe.empty());

    service.findByAccount("1").test().assertValueCount(1);
    service.findAll().test().assertValueCount(2);
    service.findById("t1").test().assertValue(t -> "t1".equals(t.getId()));
    service.findById("zz").test().assertError(ResourceNotFoundException.class);
  }
}
