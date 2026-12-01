package com.movir.movir.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registros de Resilience4j. Lee los valores de resilience4j.* del application.yml. */
@Configuration
public class ResilienceConfig {

  private static final String CB = "resilience4j.circuitbreaker.instances.riskClient.";
  private static final String RT = "resilience4j.retry.instances.riskClient.";
  private static final String TL = "resilience4j.timelimiter.instances.riskClient.";

  /** Circuit Breaker: abre si falla el 50% de las ultimas 10 llamadas. */
  @Bean
  public CircuitBreakerRegistry circuitBreakerRegistry(
      @Value("${" + CB + "slidingWindowSize:10}") int slidingWindowSize,
      @Value("${" + CB + "failureRateThreshold:50}") float failureRateThreshold,
      @Value("${" + CB + "waitDurationInOpenState:10s}") Duration waitDurationInOpenState) {
    CircuitBreakerConfig config = CircuitBreakerConfig.custom()
        .slidingWindowSize(slidingWindowSize)
        .minimumNumberOfCalls(slidingWindowSize)
        .failureRateThreshold(failureRateThreshold)
        .waitDurationInOpenState(waitDurationInOpenState)
        .build();
    return CircuitBreakerRegistry.of(config);
  }

  /** Retry: hasta 3 intentos, esperando 200 ms entre cada uno. */
  @Bean
  public RetryRegistry retryRegistry(
      @Value("${" + RT + "maxAttempts:3}") int maxAttempts,
      @Value("${" + RT + "waitDuration:200ms}") Duration waitDuration) {
    RetryConfig config = RetryConfig.custom()
        .maxAttempts(maxAttempts)
        .waitDuration(waitDuration)
        .build();
    return RetryRegistry.of(config);
  }

  /** TimeLimiter: corta la llamada si demora mas de 1 s. */
  @Bean
  public TimeLimiterRegistry timeLimiterRegistry(
      @Value("${" + TL + "timeoutDuration:1s}") Duration timeoutDuration) {
    TimeLimiterConfig config = TimeLimiterConfig.custom()
        .timeoutDuration(timeoutDuration)
        .build();
    return TimeLimiterRegistry.of(config);
  }

  /** Publica el estado del Circuit Breaker en /actuator/metrics. */
  @Bean
  public TaggedCircuitBreakerMetrics circuitBreakerMetrics(
      CircuitBreakerRegistry registry, ObjectProvider<MeterRegistry> meterRegistry) {
    TaggedCircuitBreakerMetrics metrics =
        TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(registry);
    meterRegistry.ifAvailable(metrics::bindTo);
    return metrics;
  }
}