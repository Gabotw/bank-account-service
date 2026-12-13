package com.nttdata.bootcamp.account.config;

import java.time.Clock;
import java.time.Duration;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/** Beans de infraestructura: WebClient con balanceo (Eureka), circuit breaker y reloj. */
@Configuration
public class WebClientConfig {

  /** WebClient que resuelve los nombres de servicio (http://customer-service) vía Eureka. */
  @Bean
  @LoadBalanced
  public WebClient.Builder loadBalancedWebClientBuilder() {
    return WebClient.builder();
  }

  /** Circuit breaker por defecto con el timeout externalizado (2 segundos). */
  @Bean
  public Customizer<ReactiveResilience4JCircuitBreakerFactory> defaultCircuitBreaker(
      @Value("${resilience.timeout}") Duration timeout) {
    return factory ->
        factory.configureDefault(
            id ->
                new Resilience4JConfigBuilder(id)
                    .circuitBreakerConfig(CircuitBreakerConfig.ofDefaults())
                    .timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(timeout).build())
                    .build());
  }

  /** Reloj del sistema (inyectable para poder probar reglas que dependen de la fecha). */
  @Bean
  public Clock clock() {
    return Clock.systemDefaultZone();
  }
}
