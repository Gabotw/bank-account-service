package com.nttdata.bootcamp.account.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Crea los tópicos que publica account-service (si no existen). */
@Configuration
public class KafkaTopicsConfig {

  /** Estado de las cuentas. */
  @Bean
  public NewTopic accountSnapshotsTopic(@Value("${kafka.topics.account-snapshots}") String name) {
    return TopicBuilder.name(name).partitions(1).replicas(1).build();
  }

  /** Resultados de movimientos. */
  @Bean
  public NewTopic movementResultsTopic(@Value("${kafka.topics.movement-results}") String name) {
    return TopicBuilder.name(name).partitions(1).replicas(1).build();
  }

  /** Solicitudes de movimiento (las consume account-service). */
  @Bean
  public NewTopic movementRequestsTopic(@Value("${kafka.topics.movement-requests}") String name) {
    return TopicBuilder.name(name).partitions(1).replicas(1).build();
  }
}
