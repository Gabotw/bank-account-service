package com.nttdata.bootcamp.account.policy;

import com.nttdata.bootcamp.account.client.CustomerInfo;
import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import java.time.LocalDate;
import java.util.List;

/**
 * Patrón Strategy: reglas de negocio específicas de cada tipo de cuenta.
 *
 * <p>Agregar un nuevo tipo de cuenta solo requiere una nueva implementación (principio
 * abierto/cerrado), sin modificar los servicios.
 */
public interface AccountPolicy {

  /** Tipo de cuenta que atiende esta estrategia. */
  AccountType type();

  /** Valida si el cliente puede abrir la cuenta, dadas las cuentas que ya tiene. */
  void validateOpening(CustomerInfo customer, List<Account> currentAccounts);

  /** Indica si el perfil del cliente exige tener tarjeta de crédito (VIP / PYME). */
  boolean requiresCreditCard(CustomerInfo customer);

  /** Ajusta las condiciones de la cuenta según el perfil del cliente. */
  void applyProfileConditions(Account account, CustomerInfo customer);

  /** Valida si se puede registrar un movimiento hoy. */
  void validateMovement(Account account, long movementsThisMonth, LocalDate today);
}
