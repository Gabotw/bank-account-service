package com.nttdata.bootcamp.account.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.account.dto.AccountRequest;
import com.nttdata.bootcamp.account.dto.AccountResponse;
import com.nttdata.bootcamp.account.dto.AccountUpdateRequest;
import com.nttdata.bootcamp.account.dto.AmountRequest;
import com.nttdata.bootcamp.account.dto.BalanceResponse;
import com.nttdata.bootcamp.account.dto.ProductReport;
import com.nttdata.bootcamp.account.dto.TransactionResponse;
import com.nttdata.bootcamp.account.dto.TransferRequest;
import com.nttdata.bootcamp.account.dto.TransferResponse;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.account.exception.ServiceUnavailableException;
import com.nttdata.bootcamp.account.model.AccountType;
import com.nttdata.bootcamp.account.service.AccountService;
import com.nttdata.bootcamp.account.service.MovementService;
import com.nttdata.bootcamp.account.service.ReportService;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.reactive.server.WebTestClient;

@WebFluxTest(
    controllers = {
      AccountController.class,
      TransferController.class,
      TransactionController.class,
      ReportController.class
    })
class ControllersTest {

  @Autowired private WebTestClient web;
  @MockBean private AccountService accountService;
  @MockBean private MovementService movementService;
  @MockBean private ReportService reportService;

  private final AccountResponse account =
      AccountResponse.builder().id("a1").accountNumber("191").accountType(AccountType.SAVINGS)
          .balance(BigDecimal.TEN).build();
  private final TransactionResponse tx =
      TransactionResponse.builder().id("t1").amount(BigDecimal.ONE).build();

  private AccountRequest validRequest() {
    return AccountRequest.builder().customerId("c1").accountType(AccountType.SAVINGS)
        .openingAmount(BigDecimal.ZERO).build();
  }

  @Test
  void accountCrud() {
    when(accountService.findAll()).thenReturn(Flowable.just(account));
    when(accountService.findById("a1")).thenReturn(Single.just(account));
    when(accountService.findByAccountNumber("191")).thenReturn(Single.just(account));
    when(accountService.findByCustomer("c1")).thenReturn(Flowable.just(account));
    when(accountService.create(any(AccountRequest.class))).thenReturn(Single.just(account));
    when(accountService.update(eq("a1"), any(AccountUpdateRequest.class)))
        .thenReturn(Single.just(account));
    when(accountService.delete("a1")).thenReturn(Completable.complete());

    web.get().uri("/api/v1/accounts").exchange().expectStatus().isOk();
    web.get().uri("/api/v1/accounts/a1").exchange().expectStatus().isOk()
        .expectBody().jsonPath("$.accountNumber").isEqualTo("191");
    web.get().uri("/api/v1/accounts/number/191").exchange().expectStatus().isOk();
    web.get().uri("/api/v1/accounts/customer/c1").exchange().expectStatus().isOk();
    web.post().uri("/api/v1/accounts").bodyValue(validRequest()).exchange()
        .expectStatus().isCreated();
    web.put().uri("/api/v1/accounts/a1").bodyValue(new AccountUpdateRequest()).exchange()
        .expectStatus().isOk();
    web.delete().uri("/api/v1/accounts/a1").exchange().expectStatus().isNoContent();
  }

  @Test
  void createWithInvalidBodyReturns400() {
    web.post().uri("/api/v1/accounts").bodyValue(new AccountRequest()).exchange()
        .expectStatus().isBadRequest()
        .expectBody().jsonPath("$.code").isEqualTo("VALIDATION_ERROR");
  }

  @Test
  void errorsAreMappedToHttpStatus() {
    when(accountService.findById("x")).thenReturn(Single.error(new ResourceNotFoundException("x")));
    when(accountService.create(any(AccountRequest.class)))
        .thenReturn(Single.error(new ServiceUnavailableException("down")));
    when(accountService.findAll()).thenReturn(Flowable.error(new IllegalStateException("boom")));

    web.get().uri("/api/v1/accounts/x").exchange().expectStatus().isNotFound();
    web.post().uri("/api/v1/accounts").bodyValue(validRequest()).exchange()
        .expectStatus().isEqualTo(503);
    web.get().uri("/api/v1/accounts").exchange().expectStatus().is5xxServerError();
  }

  @Test
  void balanceAndMovements() {
    when(accountService.getBalance("a1"))
        .thenReturn(Single.just(new BalanceResponse("191", AccountType.SAVINGS, BigDecimal.TEN)));
    when(movementService.findByAccount("a1")).thenReturn(Flowable.just(tx));
    when(movementService.deposit(eq("a1"), any(BigDecimal.class))).thenReturn(Single.just(tx));
    when(movementService.withdraw(eq("a1"), any(BigDecimal.class)))
        .thenReturn(Single.error(new BusinessRuleException("Saldo insuficiente")));

    web.get().uri("/api/v1/accounts/a1/balance").exchange().expectStatus().isOk()
        .expectBody().jsonPath("$.availableBalance").isEqualTo(10);
    web.get().uri("/api/v1/accounts/a1/transactions").exchange().expectStatus().isOk();
    web.post().uri("/api/v1/accounts/a1/deposits").bodyValue(new AmountRequest(BigDecimal.ONE))
        .exchange().expectStatus().isCreated();
    web.post().uri("/api/v1/accounts/a1/withdrawals").bodyValue(new AmountRequest(BigDecimal.ONE))
        .exchange().expectStatus().isEqualTo(422);
  }

  @Test
  void transferAndTransactions() {
    when(movementService.transfer(any(TransferRequest.class)))
        .thenReturn(Single.just(new TransferResponse("A", "B", BigDecimal.TEN, BigDecimal.ZERO,
            "OWN", LocalDateTime.now())));
    when(movementService.findAll()).thenReturn(Flowable.just(tx));
    when(movementService.findById("t1")).thenReturn(Single.just(tx));

    web.post().uri("/api/v1/transfers")
        .bodyValue(new TransferRequest("A", "B", BigDecimal.TEN))
        .exchange().expectStatus().isCreated()
        .expectBody().jsonPath("$.transferType").isEqualTo("OWN");
    web.get().uri("/api/v1/transactions").exchange().expectStatus().isOk();
    web.get().uri("/api/v1/transactions/t1").exchange().expectStatus().isOk();
  }

  @Test
  void reports() {
    when(reportService.productReport(any(LocalDate.class), any(LocalDate.class)))
        .thenReturn(Flowable.just(new ProductReport(AccountType.SAVINGS, 1, 2, BigDecimal.TEN,
            BigDecimal.ONE, BigDecimal.ZERO)));

    web.get().uri("/api/v1/reports/accounts/products?from=2026-12-01&to=2026-12-31")
        .exchange().expectStatus().isOk()
        .expectBody().jsonPath("$[0].product").isEqualTo("SAVINGS");
    web.get().uri("/api/v1/reports/accounts/products?from=bad&to=2026-12-31")
        .exchange().expectStatus().isBadRequest();
  }
}
