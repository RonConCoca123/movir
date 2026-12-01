package com.movir.movir.client;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.test.StepVerifier;


@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
    properties = {
        "server.port=8095",
        "risk.base-url=http://localhost:8095/mock/risk"
    })
class RiskRemoteClientTest {

  private static final BigDecimal AMOUNT_1300 = new BigDecimal("1300");

  @Autowired
  RiskRemoteClient client;

  @Autowired
  CircuitBreakerRegistry circuitBreakerRegistry;

  @BeforeEach
  void resetCircuitBreaker() {
    circuitBreakerRegistry.circuitBreaker(RiskRemoteClient.INSTANCE).reset();
  }

  @Test
  void remoteOk() {
    // Responde el remoto: 1300 > 1200 -> false
    StepVerifier.create(client.isAllowed("PEN", "DEBIT", AMOUNT_1300, false, 0))
        .expectNext(false)
        .verifyComplete();
  }

  @Test
  void remoteFailGoesToLegacyFallback() {
    // fail=true -> Retry -> fallback legado: 1300 <= 1500 -> true
    StepVerifier.create(client.isAllowed("PEN", "DEBIT", AMOUNT_1300, true, 0))
        .expectNext(true)
        .expectComplete()
        .verify(Duration.ofSeconds(10));
  }
}