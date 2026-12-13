package com.nttdata.bootcamp.account.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Cuenta bancaria (colección accounts).
 *
 * <p>Las condiciones del producto (comisiones y límites) se copian al abrir la cuenta, como en un
 * contrato: si luego cambia la configuración, las cuentas existentes conservan sus condiciones.
 */
@Document("accounts")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Account {

  @Id private String id;

  @Indexed(unique = true)
  private String accountNumber;

  private String customerId;
  private String customerType;
  private String customerProfile;
  private AccountType accountType;
  private List<String> holders;
  private List<String> signers;
  private BigDecimal balance;
  private BigDecimal maintenanceFee;
  private Integer monthlyMovementLimit;
  private Integer freeTransactions;
  private BigDecimal transactionFee;
  private Integer operationDay;
  private BigDecimal minimumDailyAverage;
  private LocalDateTime createdAt;

  /** Último periodo (yyyy-MM) procesado por el cierre mensual; evita cobrar dos veces. */
  private String lastClosingPeriod;
}
