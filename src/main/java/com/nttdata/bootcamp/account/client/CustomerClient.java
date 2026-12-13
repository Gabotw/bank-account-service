package com.nttdata.bootcamp.account.client;

import com.nttdata.bootcamp.account.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.account.exception.ServiceUnavailableException;
import io.reactivex.rxjava3.core.Single;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/** Cliente REST de customer-service protegido con circuit breaker. */
@Slf4j
@Component
public class CustomerClient {

  private final WebClient webClient;
  private final ReactiveCircuitBreakerFactory<?, ?> circuitBreakerFactory;

  /** Crea el cliente con la URL lógica del servicio (configurada en el config-server). */
  public CustomerClient(
      WebClient.Builder builder,
      ReactiveCircuitBreakerFactory<?, ?> circuitBreakerFactory,
      @Value("${clients.customer-url}") String baseUrl) {
    this.webClient = builder.clone().baseUrl(baseUrl).build();
    this.circuitBreakerFactory = circuitBreakerFactory;
  }

  /** Obtiene el tipo y perfil de un cliente. */
  public Single<CustomerInfo> findById(String customerId) {
    Mono<CustomerInfo> call =
        webClient
            .get()
            .uri("/api/v1/customers/{id}", customerId)
            .retrieve()
            .onStatus(
                status -> status.value() == HttpStatus.NOT_FOUND.value(),
                response ->
                    Mono.error(new ResourceNotFoundException("No existe cliente " + customerId)))
            .bodyToMono(CustomerInfo.class);
    return Single.fromPublisher(
        circuitBreakerFactory
            .create("customer-service")
            .run(call, ex -> fallback(customerId, ex)));
  }

  private Mono<CustomerInfo> fallback(String customerId, Throwable ex) {
    if (ex instanceof ResourceNotFoundException) {
      return Mono.error(ex);
    }
    log.error("customer-service no respondió para {}: {}", customerId, ex.toString());
    return Mono.error(
        new ServiceUnavailableException("customer-service no disponible, intente más tarde"));
  }
}
