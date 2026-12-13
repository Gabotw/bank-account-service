package com.nttdata.bootcamp.account.event;

import com.nttdata.bootcamp.account.service.MovementService;
import io.reactivex.rxjava3.core.Single;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Ejecuta las solicitudes de movimiento recibidas por Kafka usando las reglas de cuentas. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountMovementHandler {

  private static final String CREDIT = "CREDIT";

  private final MovementService movementService;

  /** Procesa la solicitud y devuelve siempre un resultado (aprobado o rechazado). */
  public Single<AccountMovementResultEvent> handle(AccountMovementRequestEvent request) {
    List<String> accounts = request.accountIds() == null ? List.of() : request.accountIds();
    if (accounts.isEmpty()) {
      return Single.just(AccountMovementResultEvent.rejected(request, "Sin cuentas asociadas"));
    }
    if (CREDIT.equals(request.operation())) {
      String accountId = accounts.get(0);
      return movementService
          .deposit(accountId, request.amount())
          .map(tx -> AccountMovementResultEvent.approved(request, accountId))
          .onErrorReturn(ex -> AccountMovementResultEvent.rejected(request, ex.getMessage()));
    }
    return tryDebit(request, accounts, 0);
  }

  /** Intenta debitar en orden: principal primero y, si no alcanza, las siguientes. */
  private Single<AccountMovementResultEvent> tryDebit(
      AccountMovementRequestEvent request, List<String> accounts, int index) {
    if (index >= accounts.size()) {
      return Single.just(
          AccountMovementResultEvent.rejected(request, "Saldo insuficiente en las cuentas asociadas"));
    }
    String accountId = accounts.get(index);
    return movementService
        .withdraw(accountId, request.amount())
        .map(tx -> AccountMovementResultEvent.approved(request, accountId))
        .onErrorResumeNext(
            ex -> {
              log.debug("Cuenta {} no pudo pagar: {}", accountId, ex.getMessage());
              return tryDebit(request, accounts, index + 1);
            });
  }
}
