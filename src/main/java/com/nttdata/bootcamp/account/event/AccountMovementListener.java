package com.nttdata.bootcamp.account.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Consume solicitudes de movimiento (débito/abono) de debit-card-service y yanki-service. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountMovementListener {

  private final ObjectMapper objectMapper;
  private final AccountMovementHandler handler;
  private final AccountEventPublisher publisher;

  /** Procesa la solicitud y publica el resultado. */
  @KafkaListener(topics = "${kafka.topics.movement-requests}")
  public void onMovementRequest(String payload) {
    try {
      AccountMovementRequestEvent request =
          objectMapper.readValue(payload, AccountMovementRequestEvent.class);
      log.info("Solicitud {} {} por {} desde {}", request.requestId(), request.operation(),
          request.amount(), request.source());
      handler.handle(request).flatMapCompletable(publisher::publishResult).blockingAwait();
    } catch (JsonProcessingException ex) {
      log.error("Mensaje inválido descartado: {}", ex.getMessage());
    }
  }
}
