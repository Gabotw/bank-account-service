package com.nttdata.bootcamp.account.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

/**
 * Solicitud de movimiento recibida por Kafka (desde debit-card-service o yanki-service).
 *
 * <p>Para DEBIT se intenta en orden cada cuenta de la lista hasta que una tenga saldo; para
 * CREDIT se abona en la primera.
 *
 * @param requestId id de correlación
 * @param source origen: DEBIT_CARD o YANKI
 * @param accountIds cuentas en orden de prioridad
 * @param operation DEBIT o CREDIT
 * @param amount monto
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountMovementRequestEvent(
    String requestId,
    String source,
    List<String> accountIds,
    String operation,
    BigDecimal amount) {}
