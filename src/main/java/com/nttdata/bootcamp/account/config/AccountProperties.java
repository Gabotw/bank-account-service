package com.nttdata.bootcamp.account.config;

import com.nttdata.bootcamp.account.model.AccountType;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Condiciones de cada producto, externalizadas en el config-server (prefijo account). */
@Data
@ConfigurationProperties(prefix = "account")
public class AccountProperties {

  /** Monto mínimo de promedio diario mensual para la cuenta de ahorro VIP. */
  private BigDecimal vipMinimumDailyAverage = BigDecimal.ZERO;

  /** Condiciones por tipo de cuenta. */
  private Map<AccountType, ProductSettings> products = new EnumMap<>(AccountType.class);

  /** Devuelve las condiciones del producto o falla si no están configuradas. */
  public ProductSettings settingsFor(AccountType type) {
    ProductSettings settings = products.get(type);
    if (settings == null) {
      throw new IllegalStateException("Falta configurar el producto " + type);
    }
    return settings;
  }

  /** Condiciones de un producto pasivo. */
  @Data
  public static class ProductSettings {
    private BigDecimal maintenanceFee = BigDecimal.ZERO;
    /** Null = sin límite de movimientos. */
    private Integer monthlyMovementLimit;
    private Integer freeTransactions = 0;
    private BigDecimal transactionFee = BigDecimal.ZERO;
    private BigDecimal minimumOpeningAmount = BigDecimal.ZERO;
    /** Día del mes en que se permite operar (solo plazo fijo). */
    private Integer operationDay;
  }
}
