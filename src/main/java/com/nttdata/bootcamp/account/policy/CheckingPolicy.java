package com.nttdata.bootcamp.account.policy;

import com.nttdata.bootcamp.account.client.CustomerInfo;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/** Cuenta corriente: con comisión de mantenimiento y sin límite de movimientos. */
@Component
public class CheckingPolicy implements AccountPolicy {

  private static final String PYME = "PYME";

  @Override
  public AccountType type() {
    return AccountType.CHECKING;
  }

  @Override
  public void validateOpening(CustomerInfo customer, List<Account> currentAccounts) {
    boolean alreadyHasOne =
        currentAccounts.stream().anyMatch(a -> a.getAccountType() == AccountType.CHECKING);
    if (customer.isPersonal() && alreadyHasOne) {
      throw new BusinessRuleException("Un cliente personal solo puede tener una cuenta corriente");
    }
  }

  @Override
  public boolean requiresCreditCard(CustomerInfo customer) {
    return PYME.equals(customer.profile());
  }

  @Override
  public void applyProfileConditions(Account account, CustomerInfo customer) {
    if (PYME.equals(customer.profile())) {
      account.setMaintenanceFee(BigDecimal.ZERO);
    }
  }

  @Override
  public void validateMovement(Account account, long movementsThisMonth, LocalDate today) {
    // Sin límite de movimientos mensuales.
  }
}
