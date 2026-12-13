package com.nttdata.bootcamp.account.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Movimiento de una cuenta bancaria (colección transactions). */
@Document("transactions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {

  @Id private String id;
  private String accountId;
  private TransactionType type;
  private BigDecimal amount;
  private BigDecimal commission;
  private BigDecimal balanceAfter;
  private String counterpartAccountNumber;
  private String description;
  private LocalDateTime createdAt;
}
