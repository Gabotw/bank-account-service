package com.nttdata.bootcamp.account.client;

import com.nttdata.bootcamp.account.exception.ServiceUnavailableException;
import io.reactivex.rxjava3.core.Single;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/** Cliente REST de credit-service protegido con circuit breaker. */
@Slf4j
@Component
public class CreditClient {

  private final WebClient webClient;
  private final ReactiveCircuitBreakerFactory<?, ?> circuitBreakerFactory;

  /** Crea el cliente con la URL lógica del servicio (configurada en el config-server). */
  public CreditClient(
      WebClient.Builder builder,
      ReactiveCircuitBreakerFactory<?, ?> circuitBreakerFactory,
      @Value("${clients.credit-url}") String baseUrl) {
    this.webClient = builder.clone().baseUrl(baseUrl).build();
    this.circuitBreakerFactory = circuitBreakerFactory;
  }

  /** Indica si el cliente tiene tarjeta de crédito y si tiene deudas vencidas. */
  public Single<CreditSummary> getSummary(String customerId) {
    Mono<CreditSummary> call =
        webClient
            .get()
            .uri("/api/v1/credits/customer/{customerId}/summary", customerId)
            .retrieve()
            .bodyToMono(CreditSummary.class);
    return Single.fromPublisher(
        circuitBreakerFactory.create("credit-service").run(call, ex -> fallback(customerId, ex)));
  }

  private Mono<CreditSummary> fallback(String customerId, Throwable ex) {
    log.error("credit-service no respondió para {}: {}", customerId, ex.toString());
    return Mono.error(
        new ServiceUnavailableException("credit-service no disponible, intente más tarde"));
  }
}
