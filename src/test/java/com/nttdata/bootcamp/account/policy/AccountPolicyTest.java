package com.nttdata.bootcamp.account.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nttdata.bootcamp.account.client.CustomerInfo;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import com.nttdata.bootcamp.account.support.TestData;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class AccountPolicyTest {

  private final AccountPolicyFactory factory = TestData.policyFactory(TestData.properties());
  private final CustomerInfo personal = new CustomerInfo("c1", "PERSONAL", "STANDARD");
  private final CustomerInfo vip = new CustomerInfo("c1", "PERSONAL", "VIP");
  private final CustomerInfo business = new CustomerInfo("b1", "BUSINESS", "STANDARD");
  private final CustomerInfo pyme = new CustomerInfo("b1", "BUSINESS", "PYME");
  private final LocalDate day15 = LocalDate.of(2026, 12, 15);

  @Test
  void factoryReturnsEachPolicy() {
    assertThat(factory.get(AccountType.SAVINGS)).isInstanceOf(SavingsPolicy.class);
    assertThat(factory.get(AccountType.CHECKING)).isInstanceOf(CheckingPolicy.class);
    assertThat(factory.get(AccountType.FIXED_TERM)).isInstanceOf(FixedTermPolicy.class);
  }

  @Test
  void factoryFailsWhenPolicyIsMissing() {
    AccountPolicyFactory empty = new AccountPolicyFactory(List.of());
    assertThatThrownBy(() -> empty.get(AccountType.SAVINGS))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void savingsRejectsBusinessAndSecondAccount() {
    AccountPolicy savings = factory.get(AccountType.SAVINGS);
    Account existing = TestData.account("1", "c1", AccountType.SAVINGS, "0");
    assertThatThrownBy(() -> savings.validateOpening(business, List.of()))
        .isInstanceOf(BusinessRuleException.class);
    assertThatThrownBy(() -> savings.validateOpening(personal, List.of(existing)))
        .isInstanceOf(BusinessRuleException.class);
    savings.validateOpening(personal, List.of());
  }

  @Test
  void savingsVipNeedsCardAndMinimumAverage() {
    AccountPolicy savings = factory.get(AccountType.SAVINGS);
    assertThat(savings.requiresCreditCard(vip)).isTrue();
    assertThat(savings.requiresCreditCard(personal)).isFalse();

    Account rich = TestData.account("1", "c1", AccountType.SAVINGS, "600");
    savings.applyProfileConditions(rich, vip);
    assertThat(rich.getMinimumDailyAverage()).isEqualByComparingTo("500");

    Account poor = TestData.account("2", "c1", AccountType.SAVINGS, "100");
    assertThatThrownBy(() -> savings.applyProfileConditions(poor, vip))
        .isInstanceOf(BusinessRuleException.class);

    Account standard = TestData.account("3", "c1", AccountType.SAVINGS, "0");
    savings.applyProfileConditions(standard, personal);
    assertThat(standard.getMinimumDailyAverage()).isNull();
  }

  @Test
  void savingsMonthlyLimit() {
    AccountPolicy savings = factory.get(AccountType.SAVINGS);
    Account account = TestData.account("1", "c1", AccountType.SAVINGS, "100");
    savings.validateMovement(account, 19, day15);
    assertThatThrownBy(() -> savings.validateMovement(account, 20, day15))
        .isInstanceOf(BusinessRuleException.class);
    account.setMonthlyMovementLimit(null);
    savings.validateMovement(account, 1000, day15);
  }

  @Test
  void checkingRules() {
    AccountPolicy checking = factory.get(AccountType.CHECKING);
    Account existing = TestData.account("1", "b1", AccountType.CHECKING, "0");
    checking.validateOpening(business, List.of(existing));
    assertThatThrownBy(() -> checking.validateOpening(personal, List.of(existing)))
        .isInstanceOf(BusinessRuleException.class);
    assertThat(checking.requiresCreditCard(pyme)).isTrue();
    assertThat(checking.requiresCreditCard(business)).isFalse();

    Account pymeAccount = TestData.account("2", "b1", AccountType.CHECKING, "0");
    checking.applyProfileConditions(pymeAccount, pyme);
    assertThat(pymeAccount.getMaintenanceFee()).isEqualByComparingTo(BigDecimal.ZERO);

    Account standard = TestData.account("3", "b1", AccountType.CHECKING, "0");
    checking.applyProfileConditions(standard, business);
    assertThat(standard.getMaintenanceFee()).isEqualByComparingTo("15");
    checking.validateMovement(standard, 999, day15);
  }

  @Test
  void fixedTermRules() {
    AccountPolicy fixed = factory.get(AccountType.FIXED_TERM);
    assertThatThrownBy(() -> fixed.validateOpening(business, List.of()))
        .isInstanceOf(BusinessRuleException.class);
    fixed.validateOpening(personal, List.of());
    assertThat(fixed.requiresCreditCard(vip)).isFalse();
    Account account = TestData.account("1", "c1", AccountType.FIXED_TERM, "1000");
    fixed.applyProfileConditions(account, vip);

    fixed.validateMovement(account, 0, day15);
    assertThatThrownBy(() -> fixed.validateMovement(account, 1, day15))
        .isInstanceOf(BusinessRuleException.class);
    assertThatThrownBy(() -> fixed.validateMovement(account, 0, day15.plusDays(1)))
        .isInstanceOf(BusinessRuleException.class);
  }
}
