package com.nttdata.bootcamp.account.policy;

import com.nttdata.bootcamp.account.model.AccountType;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Patrón Factory: entrega la estrategia correspondiente a cada tipo de cuenta. */
@Component
public class AccountPolicyFactory {

  private final Map<AccountType, AccountPolicy> policies;

  /** Registra todas las estrategias disponibles (inyectadas por Spring). */
  public AccountPolicyFactory(List<AccountPolicy> policies) {
    this.policies =
        policies.stream()
            .collect(
                Collectors.toMap(
                    AccountPolicy::type,
                    Function.identity(),
                    (a, b) -> a,
                    () -> new EnumMap<>(AccountType.class)));
  }

  /** Devuelve la estrategia del tipo de cuenta. */
  public AccountPolicy get(AccountType type) {
    AccountPolicy policy = policies.get(type);
    if (policy == null) {
      throw new IllegalStateException("No hay reglas para el tipo de cuenta " + type);
    }
    return policy;
  }
}
