package com.nttdata.bootcamp.account.controller;

import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.account.dto.AccountClosingResult;
import com.nttdata.bootcamp.account.exception.BusinessRuleException;
import com.nttdata.bootcamp.account.model.AccountType;
import com.nttdata.bootcamp.account.service.MonthlyClosingService;
import io.reactivex.rxjava3.core.Flowable;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.reactive.server.WebTestClient;

@WebFluxTest(controllers = MonthlyClosingController.class)
class MonthlyClosingControllerTest {

  @Autowired private WebTestClient web;
  @MockBean private MonthlyClosingService service;

  @Test
  void closesPeriod() {
    when(service.close("2026-11")).thenReturn(Flowable.just(new AccountClosingResult("a1", "191",
        AccountType.CHECKING, "2026-11", new BigDecimal("15"), new BigDecimal("85"), null, null,
        null)));

    web.post().uri("/api/v1/accounts/monthly-closing?period=2026-11").exchange()
        .expectStatus().isOk()
        .expectBody().jsonPath("$[0].maintenanceFeeCharged").isEqualTo(15);
  }

  @Test
  void invalidPeriodIs422() {
    when(service.close("abc")).thenReturn(Flowable.error(new BusinessRuleException("formato")));

    web.post().uri("/api/v1/accounts/monthly-closing?period=abc").exchange()
        .expectStatus().isEqualTo(422);
  }
}
