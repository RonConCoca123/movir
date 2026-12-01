package com.movir.movir.logging;

import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import java.util.Optional;
import java.util.UUID;

@Component
public class CorrelationFilter implements WebFilter {
  private static final String HEADER = "X-Correlation-Id";

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
    String corr = Optional.ofNullable(exchange.getRequest().getHeaders().getFirst(HEADER))
        .orElse(UUID.randomUUID().toString());
    // Extra: devuelve el ID en la respuesta para verlo en Postman
    exchange.getResponse().getHeaders().add(HEADER, corr);
    return chain.filter(exchange)
        .contextWrite(ctx -> ctx.put(LogContext.CORR_ID_KEY, corr));
  }
}