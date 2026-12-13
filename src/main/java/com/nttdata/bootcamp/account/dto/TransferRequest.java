package com.nttdata.bootcamp.account.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Transferencia entre dos cuentas del banco. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferRequest {

  @NotBlank private String sourceAccountNumber;
  @NotBlank private String targetAccountNumber;

  @NotNull
  @DecimalMin("0.01")
  private BigDecimal amount;
}
