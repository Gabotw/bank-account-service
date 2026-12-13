package com.nttdata.bootcamp.account.controller;

import com.nttdata.bootcamp.account.dto.AccountClosingResult;
import com.nttdata.bootcamp.account.service.MonthlyClosingService;
import io.reactivex.rxjava3.core.Flowable;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Cierre mensual manual (solo ADMIN, controlado en el gateway). */
@RestController
@RequestMapping("/api/v1/accounts/monthly-closing")
@RequiredArgsConstructor
public class MonthlyClosingController {

  private final MonthlyClosingService closingService;

  /** Cierra el periodo indicado (yyyy-MM) o, si no se envía, el mes anterior. */
  @PostMapping
  public Flowable<AccountClosingResult> close(@RequestParam(required = false) String period) {
    return closingService.close(period);
  }
}
