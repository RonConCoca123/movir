package com.movir.movir.logging;

import org.apache.logging.log4j.ThreadContext;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class LogContext {

  public static final String CORR_ID_KEY = "corrId";

  public <T> Mono<T> withMdc(Mono<T> mono) {
    return Mono.deferContextual(ctx -> {
      String corr = ctx.getOrDefault(CORR_ID_KEY, "na");
      ThreadContext.put(CORR_ID_KEY, corr);
      return mono.doFinally(sig -> ThreadContext.remove(CORR_ID_KEY));
    });
  }
}