package com.movir.movir.exception;

import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import reactor.core.publisher.Mono;

@Slf4j
@RestControllerAdvice
public class GlobalErrorHandler {

  private static final String ERROR_KEY = "error";

  @ExceptionHandler(BusinessException.class)
  public Mono<ResponseEntity<Map<String, Object>>> handleBiz(BusinessException ex) {
    return Mono.just(ResponseEntity.badRequest().body(Map.of(ERROR_KEY, ex.getMessage())));
  }

  @ExceptionHandler(WebExchangeBindException.class)
  public Mono<ResponseEntity<Map<String, Object>>> handleValidation(WebExchangeBindException ex) {
    return Mono.just(ResponseEntity.badRequest().body(Map.of(ERROR_KEY, "validation_error")));
  }

  @ExceptionHandler(Exception.class)
  public Mono<ResponseEntity<Map<String, Object>>> handleGen(Exception ex) {
    log.error("unexpected_error", ex);
    return Mono.just(ResponseEntity.status(500).body(Map.of(ERROR_KEY, "internal_error")));
  }
}