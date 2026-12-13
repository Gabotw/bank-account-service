package com.nttdata.bootcamp.account.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Ejecuta automáticamente el cierre del mes anterior según el cron configurado. */
@Slf4j
@Component
@RequiredArgsConstructor
public class MonthlyClosingScheduler {

  private final MonthlyClosingService closingService;

  /** Cierra el mes anterior (cron en account.closing.cron; "-" lo desactiva). */
  @Scheduled(cron = "${account.closing.cron:-}")
  public void closePreviousMonth() {
    long processed = closingService.close(null).count().blockingGet();
    log.info("Cierre mensual automático: {} cuentas procesadas", processed);
  }
}
