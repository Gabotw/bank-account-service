package com.nttdata.bootcamp.account.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Estado de una cuenta publicado en Kafka cada vez que cambia (alta, actualización, movimiento o
 * cierre). debit-card-service lo usa para mantener su propia copia de lectura.
 *
 * @param accountId id de la cuenta
 * @param accountNumber número de la cuenta
 * @param customerId cliente dueño
 * @param accountType tipo de cuenta
 * @param balance saldo actual
 * @param deleted true si la cuenta fue cerrada
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountSnapshotEvent(
    String accountId,
    String accountNumber,
    String customerId,
    String accountType,
    BigDecimal balance,
    boolean deleted) {}
