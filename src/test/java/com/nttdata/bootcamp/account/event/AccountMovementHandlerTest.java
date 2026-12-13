package com.nttdata.bootcamp.account.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.account.dto.TransactionResponse;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.service.MovementService;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountMovementHandlerTest {

  @Mock private MovementService movementService;
  @InjectMocks private AccountMovementHandler handler;

  private final TransactionResponse ok = TransactionResponse.builder().id("t1").build();

  private AccountMovementRequestEvent request(String operation, List<String> accounts) {
    return new AccountMovementRequestEvent("r1", "DEBIT_CARD", accounts, operation, BigDecimal.TEN);
  }

  @Test
  void debitUsesMainAccountWhenItHasBalance() {
    when(movementService.withdraw("main", BigDecimal.TEN)).thenReturn(Single.just(ok));

    handler.handle(request("DEBIT", List.of("main", "second")))
        .test()
        .assertValue(r -> "APPROVED".equals(r.status()) && "main".equals(r.accountId()));
  }

  @Test
  void debitFallsBackToNextAccount() {
    when(movementService.withdraw("main", BigDecimal.TEN))
        .thenReturn(Single.error(new BusinessRuleException("Saldo insuficiente")));
    when(movementService.withdraw("second", BigDecimal.TEN)).thenReturn(Single.just(ok));

    handler.handle(request("DEBIT", List.of("main", "second")))
        .test()
        .assertValue(r -> "second".equals(r.accountId()));
  }

  @Test
  void debitRejectedWhenNoAccountHasBalance() {
    when(movementService.withdraw(any(), any()))
        .thenReturn(Single.error(new BusinessRuleException("Saldo insuficiente")));

    handler.handle(request("DEBIT", List.of("main", "second")))
        .test()
        .assertValue(r -> "REJECTED".equals(r.status()));
  }

  @Test
  void creditDepositsInFirstAccountOrRejects() {
    when(movementService.deposit("main", BigDecimal.TEN)).thenReturn(Single.just(ok));
    handler.handle(request("CREDIT", List.of("main")))
        .test()
        .assertValue(r -> "APPROVED".equals(r.status()));

    when(movementService.deposit("gone", BigDecimal.TEN))
        .thenReturn(Single.error(new BusinessRuleException("No existe")));
    handler.handle(request("CREDIT", List.of("gone")))
        .test()
        .assertValue(r -> "REJECTED".equals(r.status()));
  }

  @Test
  void requestWithoutAccountsIsRejected() {
    handler.handle(request("DEBIT", List.of())).test()
        .assertValue(r -> "REJECTED".equals(r.status()));
    handler.handle(request("DEBIT", null)).test()
        .assertValue(r -> "REJECTED".equals(r.status()));
  }
}
