package com.nttdata.bootcamp.account.policy;

import com.nttdata.bootcamp.account.client.CustomerInfo;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/** Plazo fijo: solo personas y un único movimiento en un día específico del mes. */
@Component
public class FixedTermPolicy implements AccountPolicy {

  @Override
  public AccountType type() {
    return AccountType.FIXED_TERM;
  }

  @Override
  public void validateOpening(CustomerInfo customer, List<Account> currentAccounts) {
    if (customer.isBusiness()) {
      throw new BusinessRuleException("Un cliente empresarial no puede tener cuentas a plazo fijo");
    }
  }

  @Override
  public boolean requiresCreditCard(CustomerInfo customer) {
    return false;
  }

  @Override
  public void applyProfileConditions(Account account, CustomerInfo customer) {
    // Sin condiciones especiales por perfil.
  }

  @Override
  public void validateMovement(Account account, long movementsThisMonth, LocalDate today) {
    if (account.getOperationDay() != null && today.getDayOfMonth() != account.getOperationDay()) {
      throw new BusinessRuleException(
          "La cuenta a plazo fijo solo permite operar el día " + account.getOperationDay());
    }
    if (movementsThisMonth >= 1) {
      throw new BusinessRuleException("La cuenta a plazo fijo ya tuvo su movimiento del mes");
    }
  }
}
