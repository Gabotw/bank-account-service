package com.nttdata.bootcamp.account.support;

import com.nttdata.bootcamp.account.config.AccountProperties;
import com.nttdata.bootcamp.account.config.AccountProperties.ProductSettings;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import com.nttdata.bootcamp.account.policy.AccountPolicyFactory;
import com.nttdata.bootcamp.account.policy.CheckingPolicy;
import com.nttdata.bootcamp.account.policy.FixedTermPolicy;
import com.nttdata.bootcamp.account.policy.SavingsPolicy;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/** Datos de prueba compartidos. */
public final class TestData {

  /** Reloj fijo: 15 de diciembre de 2026 (día de operación del plazo fijo). */
  public static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC);

  private TestData() {}

  /** Propiedades equivalentes a las del config-server. */
  public static AccountProperties properties() {
    AccountProperties props = new AccountProperties();
    props.setVipMinimumDailyAverage(new BigDecimal("500"));
    props.getProducts().put(AccountType.SAVINGS, settings("0", 20, 10, "2", "0", null));
    props.getProducts().put(AccountType.CHECKING, settings("15", null, 20, "1.5", "0", null));
    props.getProducts().put(AccountType.FIXED_TERM, settings("0", 1, 1, "0", "500", 15));
    return props;
  }

  /** Fábrica con las tres estrategias reales. */
  public static AccountPolicyFactory policyFactory(AccountProperties props) {
    return new AccountPolicyFactory(
        List.of(new SavingsPolicy(props), new CheckingPolicy(), new FixedTermPolicy()));
  }

  /** Cuenta de prueba. */
  public static Account account(String id, String customerId, AccountType type, String balance) {
    AccountProperties.ProductSettings s = properties().settingsFor(type);
    return Account.builder()
        .id(id)
        .accountNumber("191000000000" + id)
        .customerId(customerId)
        .accountType(type)
        .holders(List.of(customerId))
        .balance(new BigDecimal(balance))
        .maintenanceFee(s.getMaintenanceFee())
        .monthlyMovementLimit(s.getMonthlyMovementLimit())
        .freeTransactions(s.getFreeTransactions())
        .transactionFee(s.getTransactionFee())
        .operationDay(s.getOperationDay())
        .createdAt(LocalDateTime.of(2026, 12, 10, 9, 0))
        .build();
  }

  private static ProductSettings settings(
      String fee, Integer limit, int free, String txFee, String minOpening, Integer day) {
    ProductSettings s = new ProductSettings();
    s.setMaintenanceFee(new BigDecimal(fee));
    s.setMonthlyMovementLimit(limit);
    s.setFreeTransactions(free);
    s.setTransactionFee(new BigDecimal(txFee));
    s.setMinimumOpeningAmount(new BigDecimal(minOpening));
    s.setOperationDay(day);
    return s;
  }
}
