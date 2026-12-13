package com.nttdata.bootcamp.account.service;

import com.nttdata.bootcamp.account.dto.AccountClosingResult;
import io.reactivex.rxjava3.core.Flowable;

/** Cierre mensual de cuentas: comisión de mantenimiento y control del promedio diario VIP. */
public interface MonthlyClosingService {

  /**
   * Ejecuta el cierre de un periodo.
   *
   * @param period periodo yyyy-MM; si es nulo se cierra el mes anterior
   * @return resultado por cada cuenta procesada (las ya cerradas en ese periodo se omiten)
   */
  Flowable<AccountClosingResult> close(String period);
}
