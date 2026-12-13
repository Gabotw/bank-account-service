package com.nttdata.bootcamp.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.account.client.CreditClient;
import com.nttdata.bootcamp.account.client.CreditSummary;
import com.nttdata.bootcamp.account.client.CustomerClient;
import com.nttdata.bootcamp.account.client.CustomerInfo;
import com.nttdata.bootcamp.account.config.AccountProperties;
import com.nttdata.bootcamp.account.dto.AccountRequest;
import com.nttdata.bootcamp.account.dto.AccountUpdateRequest;
import com.nttdata.bootcamp.account.event.AccountEventPublisher;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import com.nttdata.bootcamp.account.model.Transaction;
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
class AccountServiceImplTest {

  @Mock private AccountRepository accountRepository;
  @Mock private TransactionRepository transactionRepository;
  @Mock private CustomerClient customerClient;
  @Mock private CreditClient creditClient;
  @Mock private AccountNumberGenerator numberGenerator;
  @Mock private AccountEventPublisher eventPublisher;

  private AccountServiceImpl service;

  @BeforeEach
  void setUp() {
    AccountProperties props = TestData.properties();
    service =
        new AccountServiceImpl(
            accountRepository,
            transactionRepository,
            customerClient,
            creditClient,
            TestData.policyFactory(props),
            props,
            numberGenerator,
            TestData.CLOCK,
            eventPublisher);
    lenient()
        .when(eventPublisher.publishSnapshot(any(Account.class), org.mockito.ArgumentMatchers.anyBoolean()))
        .thenReturn(Completable.complete());
    lenient().when(numberGenerator.next()).thenReturn("19100000000099");
    lenient()
        .when(accountRepository.save(any(Account.class)))
        .thenAnswer(
            inv -> {
              Account a = inv.getArgument(0, Account.class);
              if (a.getId() == null) {
                a.setId("new");
              }
              return Single.just(a);
            });
    lenient()
        .when(transactionRepository.save(any(Transaction.class)))
        .thenAnswer(inv -> Single.just(inv.getArgument(0, Transaction.class)));
  }

  private void customer(String id, String type, String profile, boolean card, boolean overdue) {
    when(customerClient.findById(id)).thenReturn(Single.just(new CustomerInfo(id, type, profile)));
    when(creditClient.getSummary(id)).thenReturn(Single.just(new CreditSummary(id, card, overdue)));
  }

  private AccountRequest request(String customerId, AccountType type, String amount) {
    return AccountRequest.builder()
        .customerId(customerId)
        .accountType(type)
        .openingAmount(new BigDecimal(amount))
        .build();
  }

  @Test
  void opensSavingsAccountAndRegistersOpeningDeposit() {
    customer("c1", "PERSONAL", "STANDARD", false, false);
    when(accountRepository.findByCustomerId("c1")).thenReturn(Flowable.empty());

    service.create(request("c1", AccountType.SAVINGS, "100"))
        .test()
        .assertValue(
            a -> a.getBalance().compareTo(new BigDecimal("100")) == 0
                && a.getHolders().equals(List.of("c1"))
                && a.getMonthlyMovementLimit() == 20)
        .assertComplete();
    verify(transactionRepository).save(any(Transaction.class));
  }

  @Test
  void opensAccountWithZeroAmountWithoutOpeningMovement() {
    customer("c1", "PERSONAL", "STANDARD", false, false);
    when(accountRepository.findByCustomerId("c1")).thenReturn(Flowable.empty());

    service.create(request("c1", AccountType.CHECKING, "0")).test().assertComplete();
    verify(transactionRepository, never()).save(any(Transaction.class));
  }

  @Test
  void rejectsSecondSavingsAccount() {
    customer("c1", "PERSONAL", "STANDARD", false, false);
    when(accountRepository.findByCustomerId("c1"))
        .thenReturn(Flowable.just(TestData.account("1", "c1", AccountType.SAVINGS, "0")));

    service.create(request("c1", AccountType.SAVINGS, "0"))
        .test()
        .assertError(BusinessRuleException.class);
    verify(accountRepository, never()).save(any(Account.class));
  }

  @Test
  void rejectsFixedTermBelowMinimumOpening() {
    customer("c1", "PERSONAL", "STANDARD", false, false);
    when(accountRepository.findByCustomerId("c1")).thenReturn(Flowable.empty());

    service.create(request("c1", AccountType.FIXED_TERM, "100"))
        .test()
        .assertError(BusinessRuleException.class);
  }

  @Test
  void vipSavingsRequiresCreditCard() {
    customer("c1", "PERSONAL", "VIP", false, false);

    service.create(request("c1", AccountType.SAVINGS, "600"))
        .test()
        .assertError(BusinessRuleException.class);
  }

  @Test
  void vipSavingsWithCreditCardGetsMinimumDailyAverage() {
    customer("c1", "PERSONAL", "VIP", true, false);
    when(accountRepository.findByCustomerId("c1")).thenReturn(Flowable.empty());

    service.create(request("c1", AccountType.SAVINGS, "600"))
        .test()
        .assertValue(a -> a.getMinimumDailyAverage().compareTo(new BigDecimal("500")) == 0);
  }

  @Test
  void pymeCheckingHasNoMaintenanceFeeAndKeepsHoldersAndSigners() {
    customer("b1", "BUSINESS", "PYME", true, false);
    when(accountRepository.findByCustomerId("b1")).thenReturn(Flowable.empty());
    AccountRequest req = request("b1", AccountType.CHECKING, "0");
    req.setHolders(List.of("p2", "b1"));
    req.setSigners(List.of("s1"));

    service.create(req)
        .test()
        .assertValue(
            a -> a.getMaintenanceFee().signum() == 0
                && a.getHolders().equals(List.of("b1", "p2"))
                && a.getSigners().equals(List.of("s1")));
  }

  @Test
  void customerWithOverdueDebtCannotOpenAccounts() {
    customer("c1", "PERSONAL", "STANDARD", true, true);

    service.create(request("c1", AccountType.CHECKING, "0"))
        .test()
        .assertError(BusinessRuleException.class);
  }

  @Test
  void findOperations() {
    Account account = TestData.account("1", "c1", AccountType.SAVINGS, "50");
    when(accountRepository.findAll()).thenReturn(Flowable.just(account));
    when(accountRepository.findById("1")).thenReturn(Maybe.just(account));
    when(accountRepository.findById("x")).thenReturn(Maybe.empty());
    when(accountRepository.findByCustomerId("c1")).thenReturn(Flowable.just(account));
    when(accountRepository.findByAccountNumber("1910000000001")).thenReturn(Maybe.just(account));
    when(accountRepository.findByAccountNumber("000")).thenReturn(Maybe.empty());

    service.findAll().test().assertValueCount(1);
    service.findById("1").test().assertValue(a -> "1".equals(a.getId()));
    service.findById("x").test().assertError(ResourceNotFoundException.class);
    service.findByCustomer("c1").test().assertValueCount(1);
    service.findByAccountNumber("1910000000001").test().assertComplete();
    service.findByAccountNumber("000").test().assertError(ResourceNotFoundException.class);
    service.getBalance("1")
        .test()
        .assertValue(b -> b.availableBalance().compareTo(new BigDecimal("50")) == 0);
  }

  @Test
  void updateKeepsOwnerAsHolder() {
    Account account = TestData.account("1", "b1", AccountType.CHECKING, "0");
    when(accountRepository.findById("1")).thenReturn(Maybe.just(account));

    service.update("1", AccountUpdateRequest.builder().holders(List.of("p9")).build())
        .test()
        .assertValue(a -> a.getHolders().equals(List.of("b1", "p9")) && a.getSigners().isEmpty());
  }

  @Test
  void deleteOnlyWhenBalanceIsZero() {
    Account empty = TestData.account("1", "c1", AccountType.SAVINGS, "0");
    Account withMoney = TestData.account("2", "c1", AccountType.SAVINGS, "10");
    when(accountRepository.findById("1")).thenReturn(Maybe.just(empty));
    when(accountRepository.findById("2")).thenReturn(Maybe.just(withMoney));
    when(accountRepository.delete(empty)).thenReturn(Completable.complete());

    service.delete("1").test().assertComplete();
    service.delete("2").test().assertError(BusinessRuleException.class);
    assertThat(withMoney.getBalance()).isEqualByComparingTo("10");
  }
}
