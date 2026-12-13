package com.nttdata.bootcamp.account.controller;

import com.nttdata.bootcamp.account.dto.TransferRequest;
import com.nttdata.bootcamp.account.dto.TransferResponse;
import com.nttdata.bootcamp.account.service.MovementService;
import io.reactivex.rxjava3.core.Single;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Transferencias entre cuentas del banco. */
@RestController
@RequestMapping("/api/v1/transfers")
@RequiredArgsConstructor
public class TransferController {

  private final MovementService movementService;

  /** Realiza una transferencia (propia o a terceros). */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Single<TransferResponse> transfer(@Valid @RequestBody TransferRequest request) {
    return movementService.transfer(request);
  }
}
