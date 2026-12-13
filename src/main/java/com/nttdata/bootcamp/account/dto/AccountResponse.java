package com.nttdata.bootcamp.account.dto;

import com.nttdata.bootcamp.account.model.AccountType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Cuenta devuelta por la API. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountResponse {

  private String id;
  private String accountNumber;
  private String customerId;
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
}
