package com.nttdata.bootcamp.account.controller;

import com.nttdata.bootcamp.account.dto.ProductReport;
import com.nttdata.bootcamp.account.service.ReportService;
import io.reactivex.rxjava3.core.Flowable;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Reportes de productos pasivos. */
@RestController
@RequestMapping("/api/v1/reports/accounts")
@RequiredArgsConstructor
public class ReportController {

  private final ReportService reportService;

  /** Reporte general por producto entre dos fechas (formato yyyy-MM-dd). */
  @GetMapping("/products")
  public Flowable<ProductReport> productReport(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return reportService.productReport(from, to);
  }
}
