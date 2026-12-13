package com.nttdata.bootcamp.account.dto;

import com.nttdata.bootcamp.account.model.AccountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Datos para abrir una cuenta. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountRequest {

  @NotBlank private String customerId;
  @NotNull private AccountType accountType;

  @NotNull
  @DecimalMin("0.00")
  private BigDecimal openingAmount;

  /** Titulares adicionales (cuentas empresariales). El cliente siempre es titular. */
  private List<String> holders;

  /** Firmantes autorizados (cuentas empresariales). */
  private List<String> signers;
}
