package com.nttdata.bootcamp.account.policy;

import com.nttdata.bootcamp.account.client.CustomerInfo;
import com.nttdata.bootcamp.account.config.AccountProperties;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Cuenta de ahorro: solo personas, máximo una por cliente y límite de movimientos mensuales. */
@Component
@RequiredArgsConstructor
public class SavingsPolicy implements AccountPolicy {

  private static final String VIP = "VIP";

  private final AccountProperties properties;

  @Override
  public AccountType type() {
    return AccountType.SAVINGS;
  }

  @Override
  public void validateOpening(CustomerInfo customer, List<Account> currentAccounts) {
    if (customer.isBusiness()) {
      throw new BusinessRuleException("Un cliente empresarial no puede tener cuenta de ahorro");
    }
    boolean alreadyHasOne =
        currentAccounts.stream().anyMatch(a -> a.getAccountType() == AccountType.SAVINGS);
    if (alreadyHasOne) {
      throw new BusinessRuleException("El cliente ya tiene una cuenta de ahorro");
    }
  }

  @Override
  public boolean requiresCreditCard(CustomerInfo customer) {
    return VIP.equals(customer.profile());
  }

  @Override
  public void applyProfileConditions(Account account, CustomerInfo customer) {
    if (VIP.equals(customer.profile())) {
      account.setMinimumDailyAverage(properties.getVipMinimumDailyAverage());
      if (account.getBalance().compareTo(properties.getVipMinimumDailyAverage()) < 0) {
        throw new BusinessRuleException(
            "La cuenta de ahorro VIP requiere abrir con al menos el promedio diario mínimo de "
                + properties.getVipMinimumDailyAverage());
      }
    }
  }

  @Override
  public void validateMovement(Account account, long movementsThisMonth, LocalDate today) {
    Integer limit = account.getMonthlyMovementLimit();
    if (limit != null && movementsThisMonth >= limit) {
      throw new BusinessRuleException(
          "Se alcanzó el límite de " + limit + " movimientos mensuales de la cuenta de ahorro");
    }
  }
}
