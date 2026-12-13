package com.nttdata.bootcamp.account.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Resultado de una solicitud de movimiento, publicado en Kafka.
 *
 * @param requestId id de correlación de la solicitud
 * @param source origen de la solicitud (para que cada servicio filtre lo suyo)
 * @param status APPROVED o REJECTED
 * @param accountId cuenta afectada (si fue aprobado)
 * @param reason motivo del rechazo
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountMovementResultEvent(
    String requestId, String source, String status, String accountId, String reason) {

  /** Resultado aprobado. */
  public static AccountMovementResultEvent approved(
      AccountMovementRequestEvent request, String accountId) {
    return new AccountMovementResultEvent(
        request.requestId(), request.source(), "APPROVED", accountId, null);
  }

  /** Resultado rechazado. */
  public static AccountMovementResultEvent rejected(
      AccountMovementRequestEvent request, String reason) {
    return new AccountMovementResultEvent(
        request.requestId(), request.source(), "REJECTED", null, reason);
  }
}
