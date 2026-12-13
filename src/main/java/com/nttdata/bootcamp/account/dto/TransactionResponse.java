package com.nttdata.bootcamp.account.dto;

import com.nttdata.bootcamp.account.model.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Movimiento devuelto por la API. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse {

  private String id;
  private String accountId;
  private TransactionType type;
  private BigDecimal amount;
  private BigDecimal commission;
  private BigDecimal balanceAfter;
  private String counterpartAccountNumber;
  private String description;
  private LocalDateTime createdAt;
}
