package com.movir.movir.controller;

import java.math.BigDecimal;
import java.time.Duration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;


@RestController
@RequestMapping("/mock/risk")
public class MockRiskController {

  private static final BigDecimal REMOTE_MAX_DEBIT = new BigDecimal("1200");

  @GetMapping("/allow")
  public Mono<Boolean> allow(@RequestParam String currency,
                             @RequestParam String type,
                             @RequestParam BigDecimal amount,
                             @RequestParam(defaultValue = "false") boolean fail,
                             @RequestParam(defaultValue = "0") long delayMs) {
    if (fail) {
      return Mono.error(new IllegalStateException("risk_down"));
    }
    boolean rejected = "DEBIT".equalsIgnoreCase(type) && amount.compareTo(REMOTE_MAX_DEBIT) > 0;
    return Mono.just(!rejected).delayElement(Duration.ofMillis(delayMs));
  }
}