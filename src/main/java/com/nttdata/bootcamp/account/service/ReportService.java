package com.nttdata.bootcamp.account.service;

import com.nttdata.bootcamp.account.dto.ProductReport;
import io.reactivex.rxjava3.core.Flowable;
import java.time.LocalDate;

/** Reportes de productos pasivos. */
public interface ReportService {

  /** Reporte general por producto en un intervalo de fechas (inclusive). */
  Flowable<ProductReport> productReport(LocalDate from, LocalDate to);
}
