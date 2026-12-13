package com.nttdata.bootcamp.account.controller;

import com.nttdata.bootcamp.account.dto.TransactionResponse;
import com.nttdata.bootcamp.account.service.MovementService;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Consulta de movimientos de cuentas. */
@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

  private final MovementService movementService;

  /** Lista todos los movimientos. */
  @GetMapping
  public Flowable<TransactionResponse> findAll() {
    return movementService.findAll();
  }

  /** Obtiene un movimiento por id. */
  @GetMapping("/{id}")
  public Single<TransactionResponse> findById(@PathVariable String id) {
    return movementService.findById(id);
  }
}
