package com.nttdata.bootcamp.account.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Resultado de una transferencia.
 *
 * @param sourceAccountNumber cuenta de origen
 * @param targetAccountNumber cuenta de destino
 * @param amount monto transferido
 * @param commission comisión cobrada en la cuenta de origen
 * @param transferType OWN (mismo cliente) o THIRD_PARTY (tercero)
 * @param createdAt fecha de la operación
 */
public record TransferResponse(
    String sourceAccountNumber,
    String targetAccountNumber,
    BigDecimal amount,
    BigDecimal commission,
    String transferType,
    LocalDateTime createdAt) {}
