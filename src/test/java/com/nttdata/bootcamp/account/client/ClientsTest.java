package com.nttdata.bootcamp.account.client;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.account.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.account.exception.ServiceUnavailableException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

class ClientsTest {

  private ReactiveCircuitBreakerFactory<?, ?> factory;

  @BeforeEach
  @SuppressWarnings("unchecked")
  void setUp() {
    factory = mock(ReactiveCircuitBreakerFactory.class);
    when(factory.create(anyString()))
        .thenReturn(
            new ReactiveCircuitBreaker() {
              @Override
              public <T> Mono<T> run(Mono<T> toRun, Function<Throwable, Mono<T>> fallback) {
                return toRun.onErrorResume(fallback);
              }

              @Override
              public <T> Flux<T> run(Flux<T> toRun, Function<Throwable, Flux<T>> fallback) {
                return toRun.onErrorResume(fallback);
              }
            });
  }

  private WebClient.Builder respond(HttpStatus status, String json) {
    return WebClient.builder()
        .exchangeFunction(
            request ->
                Mono.just(
                    ClientResponse.create(status)
                        .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .body(json)
                        .build()));
  }

  @Test
  void customerClientReturnsCustomer() {
    CustomerClient client =
        new CustomerClient(
            respond(HttpStatus.OK, "{\"id\":\"c1\",\"type\":\"PERSONAL\",\"profile\":\"VIP\"}"),
            factory,
            "http://customer-service");

    client.findById("c1")
        .test()
        .awaitDone(5, TimeUnit.SECONDS)
        .assertValue(c -> c.isPersonal() && !c.isBusiness() && "VIP".equals(c.profile()));
  }

  @Test
  void customerClientMaps404ToNotFound() {
    CustomerClient client =
        new CustomerClient(respond(HttpStatus.NOT_FOUND, "{}"), factory, "http://customer-service");

    client.findById("x")
        .test()
        .awaitDone(5, TimeUnit.SECONDS)
        .assertError(ResourceNotFoundException.class);
  }

  @Test
  void customerClientFallbackOnServerError() {
    CustomerClient client =
        new CustomerClient(
            respond(HttpStatus.INTERNAL_SERVER_ERROR, "{}"), factory, "http://customer-service");

    client.findById("c1")
        .test()
        .awaitDone(5, TimeUnit.SECONDS)
        .assertError(ServiceUnavailableException.class);
  }

  @Test
  void creditClientReturnsSummary() {
    CreditClient client =
        new CreditClient(
            respond(HttpStatus.OK,
                "{\"customerId\":\"c1\",\"hasCreditCard\":true,\"hasOverdueDebt\":false}"),
            factory,
            "http://credit-service");

    client.getSummary("c1")
        .test()
        .awaitDone(5, TimeUnit.SECONDS)
        .assertValue(s -> s.hasCreditCard() && !s.hasOverdueDebt());
  }

  @Test
  void creditClientFallbackOnServerError() {
    CreditClient client =
        new CreditClient(
            respond(HttpStatus.SERVICE_UNAVAILABLE, "{}"), factory, "http://credit-service");

    client.getSummary("c1")
        .test()
        .awaitDone(5, TimeUnit.SECONDS)
        .assertError(ServiceUnavailableException.class);
  }
}
