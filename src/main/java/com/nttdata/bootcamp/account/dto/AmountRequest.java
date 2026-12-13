package com.nttdata.bootcamp.account.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Monto de un depósito o retiro. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AmountRequest {

  @NotNull
  @DecimalMin("0.01")
  private BigDecimal amount;
}
