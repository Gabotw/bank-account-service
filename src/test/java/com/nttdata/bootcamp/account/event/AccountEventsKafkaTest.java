package com.nttdata.bootcamp.account.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.account.model.Account;
import com.nttdata.bootcamp.account.model.AccountType;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

class AccountEventsKafkaTest {

  private KafkaTemplate<String, String> kafkaTemplate;
  private AccountEventPublisher publisher;
  private final ObjectMapper mapper = new ObjectMapper();

  @BeforeEach
  @SuppressWarnings("unchecked")
  void setUp() {
    kafkaTemplate = mock(KafkaTemplate.class);
    publisher = new AccountEventPublisher(kafkaTemplate, mapper, "snapshots", "results");
  }

  private Account account() {
    return Account.builder().id("a1").accountNumber("191").customerId("c1")
        .accountType(AccountType.SAVINGS).balance(BigDecimal.TEN).build();
  }

  @Test
  void publishesSnapshotAndResult() {
    when(kafkaTemplate.send(anyString(), anyString(), anyString()))
        .thenReturn(CompletableFuture.completedFuture(null));

    publisher.publishSnapshot(account(), false).test().assertComplete();
    publisher.publishResult(new AccountMovementResultEvent("r1", "YANKI", "APPROVED", "a1", null))
        .test().assertComplete();
    verify(kafkaTemplate).send(eq("snapshots"), eq("a1"), anyString());
    verify(kafkaTemplate).send(eq("results"), eq("r1"), anyString());
  }

  @Test
  void snapshotErrorsDoNotBreakTheOperation() {
    when(kafkaTemplate.send(anyString(), anyString(), anyString()))
        .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("kafka down")));

    publisher.publishSnapshot(account(), true).test().assertComplete();
  }

  @Test
  void listenerProcessesRequestAndIgnoresInvalidMessages() throws Exception {
    AccountMovementHandler handler = mock(AccountMovementHandler.class);
    AccountEventPublisher pub = mock(AccountEventPublisher.class);
    AccountMovementListener listener = new AccountMovementListener(mapper, handler, pub);
    AccountMovementResultEvent result =
        new AccountMovementResultEvent("r1", "YANKI", "APPROVED", "a1", null);
    when(handler.handle(any())).thenReturn(Single.just(result));
    when(pub.publishResult(result)).thenReturn(io.reactivex.rxjava3.core.Completable.complete());

    listener.onMovementRequest(mapper.writeValueAsString(new AccountMovementRequestEvent(
        "r1", "YANKI", java.util.List.of("a1"), "DEBIT", BigDecimal.ONE)));
    listener.onMovementRequest("{no es json");

    verify(pub).publishResult(result);
    verify(handler, never()).handle(eq(null));
  }
}
