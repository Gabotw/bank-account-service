package com.nttdata.bootcamp.account.event;

import com.nttdata.bootcamp.account.model.Account;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.reactivex.rxjava3.core.Completable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Publica eventos de account-service en Kafka (JSON). */
@Slf4j
@Component
public class AccountEventPublisher {

  private final KafkaTemplate<String, String> kafkaTemplate;
  private final ObjectMapper objectMapper;
  private final String snapshotsTopic;
  private final String resultsTopic;

  /** Crea el publicador con los tópicos externalizados en el config-server. */
  public AccountEventPublisher(
      KafkaTemplate<String, String> kafkaTemplate,
      ObjectMapper objectMapper,
      @Value("${kafka.topics.account-snapshots}") String snapshotsTopic,
      @Value("${kafka.topics.movement-results}") String resultsTopic) {
    this.kafkaTemplate = kafkaTemplate;
    this.objectMapper = objectMapper;
    this.snapshotsTopic = snapshotsTopic;
    this.resultsTopic = resultsTopic;
  }

  /**
   * Publica el estado actual de la cuenta. Si Kafka falla, solo se registra: la operación
   * bancaria ya se completó y no debe revertirse por un error de mensajería.
   */
  public Completable publishSnapshot(Account account, boolean deleted) {
    AccountSnapshotEvent event =
        new AccountSnapshotEvent(
            account.getId(),
            account.getAccountNumber(),
            account.getCustomerId(),
            String.valueOf(account.getAccountType()),
            account.getBalance(),
            deleted);
    return send(snapshotsTopic, account.getId(), event)
        .doOnError(ex -> log.warn("No se pudo publicar la cuenta {}: {}", account.getId(),
            ex.getMessage()))
        .onErrorComplete();
  }

  /** Publica el resultado de una solicitud de movimiento. */
  public Completable publishResult(AccountMovementResultEvent result) {
    return send(resultsTopic, result.requestId(), result)
        .doOnComplete(() -> log.info("Resultado {} -> {}", result.requestId(), result.status()));
  }

  private Completable send(String topic, String key, Object event) {
    return Completable.defer(
        () ->
            Completable.fromCompletionStage(
                kafkaTemplate.send(topic, key, objectMapper.writeValueAsString(event))));
  }
}
