package com.movir.movir.service;
import com.movir.movir.dto.CreateTxRequest;
import com.movir.movir.exception.BusinessException;
import com.movir.movir.logging.LogContext;
import com.movir.movir.model.Account;
import com.movir.movir.model.Transaction;
import com.movir.movir.repository.AccountRepository;
import com.movir.movir.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.movir.movir.client.RiskRemoteClient;

import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.core.scheduler.Schedulers;
import java.math.BigDecimal;
import java.time.Instant;

@Slf4j 
@Service
@RequiredArgsConstructor
public class TransactionService {
    
  private final AccountRepository accountRepo;
  private final TransactionRepository txRepo;
  private final RiskRemoteClient riskClient;
  private final Sinks.Many<Transaction> txSink;
  private final LogContext logContext;

  public Mono<Transaction> create(CreateTxRequest req) {
  log.debug("Creating tx {}", req);

  Mono<Transaction> logic = accountRepo.findByNumber(req.getAccountNumber())
      .switchIfEmpty(Mono.error(new BusinessException("account_not_found")))
      .flatMap(acc -> validateAndApply(acc, req))
      .onErrorMap(IllegalStateException.class, e -> new BusinessException(e.getMessage()));

  return logContext.withMdc(logic)
      .doOnSuccess(tx -> log.info("tx_created account={} amount={}",
          req.getAccountNumber(), req.getAmount()));
}

  private Mono<Transaction> validateAndApply(Account acc, CreateTxRequest req) {
    String type = req.getType().toUpperCase();
    BigDecimal amount = req.getAmount();

    // 1) Riesgo (bloqueante envuelto -> elastic)
    return riskClient.isAllowed(acc.getCurrency(), type, amount)
      .flatMap(allowed -> {
       if (!Boolean.TRUE.equals(allowed)) {
          return Mono.error(new BusinessException("risk_rejected"));
        }
        // 2) Reglas de negocio
        if ("DEBIT".equals(type) && acc.getBalance().compareTo(amount) < 0) {
          return Mono.error(new BusinessException("insufficient_funds"));
        }
        // 3) Actualiza balance
        return Mono.just(acc).publishOn(Schedulers.parallel())
          .map(a -> {
            BigDecimal newBal = "DEBIT".equals(type) ? a.getBalance().subtract(amount) : a.getBalance().add(amount);
            a.setBalance(newBal);
            return a;
          })
          .flatMap(accountRepo::save)
          // 4) Persiste transacción
          .flatMap(saved -> txRepo.save(Transaction.builder()
              .accountId(saved.getId())
              .type(type)
              .amount(amount)
              .timestamp(Instant.now())
              .status("OK")
              .build()))
          // 5) Notifica por SSE
          .doOnNext(tx -> txSink.tryEmitNext(tx));
      });
  }

  public Flux<Transaction> byAccount(String accountNumber) {
    return accountRepo.findByNumber(accountNumber)
      .switchIfEmpty(Mono.error(new BusinessException("account_not_found")))
      .flatMapMany(acc -> txRepo.findByAccountIdOrderByTimestampDesc(acc.getId()));
  }

  public Flux<ServerSentEvent<Transaction>> stream() {
    return txSink.asFlux()
      .map(tx -> ServerSentEvent.builder(tx).event("transaction").build());
  }
}
