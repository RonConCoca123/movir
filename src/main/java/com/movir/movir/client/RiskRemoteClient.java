package com.movir.movir.client;

import com.movir.movir.service.RiskService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import io.github.resilience4j.reactor.retry.RetryOperator;
import io.github.resilience4j.reactor.timelimiter.TimeLimiterOperator;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import java.math.BigDecimal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/** Cliente de riesgo remoto con TimeLimiter + CircuitBreaker + Retry y fallback al legado JPA. */
@Slf4j
@Service
public class RiskRemoteClient {

  public static final String INSTANCE = "riskClient";

  private final WebClient riskWebClient;
  private final RiskService legacy;
  private final CircuitBreaker circuitBreaker;
  private final Retry retry;
  private final TimeLimiter timeLimiter;
  private final boolean mockFail;
  private final long mockDelayMs;

  public RiskRemoteClient(WebClient riskWebClient,
                          RiskService legacy,
                          CircuitBreakerRegistry circuitBreakerRegistry,
                          RetryRegistry retryRegistry,
                          TimeLimiterRegistry timeLimiterRegistry,
                          @Value("${risk.mock.fail:false}") boolean mockFail,
                          @Value("${risk.mock.delay-ms:200}") long mockDelayMs) {
    this.riskWebClient = riskWebClient;
    this.legacy = legacy;
    this.circuitBreaker = circuitBreakerRegistry.circuitBreaker(INSTANCE);
    this.retry = retryRegistry.retry(INSTANCE);
    this.timeLimiter = timeLimiterRegistry.timeLimiter(INSTANCE);
    this.mockFail = mockFail;
    this.mockDelayMs = mockDelayMs;
  }

  /** Usa fail/delay definidos en application.yml. */
  public Mono<Boolean> isAllowed(String currency, String type, BigDecimal amount) {
    return isAllowed(currency, type, amount, mockFail, mockDelayMs);
  }

  /** Permite forzar fail/delay (lo usan los tests). */
  public Mono<Boolean> isAllowed(String currency, String type, BigDecimal amount,
                                 boolean fail, long delayMs) {
    return riskWebClient.get()
        .uri(uri -> uri.path("/allow")
            .queryParam("currency", currency)
            .queryParam("type", type)
            .queryParam("amount", amount)
            .queryParam("fail", fail)
            .queryParam("delayMs", delayMs)
            .build())
        .retrieve()
        .bodyToMono(Boolean.class)
        // Mismo orden que las anotaciones: Retry( CircuitBreaker( TimeLimiter( llamada )))
        .transformDeferred(TimeLimiterOperator.of(timeLimiter))
        .transformDeferred(CircuitBreakerOperator.of(circuitBreaker))
        .transformDeferred(RetryOperator.of(retry))
        .doOnNext(allowed -> log.debug("risk_remote_ok allowed={}", allowed))
        .onErrorResume(ex -> fallback(currency, type, amount, ex));
  }

  /** Fallback: modulo legado JPA (ya corre en boundedElastic). */
  Mono<Boolean> fallback(String currency, String type, BigDecimal amount, Throwable ex) {
    log.warn("risk_remote_fallback cause={}", ex.getClass().getSimpleName());
    return legacy.isAllowed(currency, type, amount);
  }
}