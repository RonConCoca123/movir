package com.movir.movir.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.movir.movir.dto.CreateTxRequest;
import com.movir.movir.exception.BusinessException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.test.StepVerifier;

@SpringBootTest
class TransactionServiceTest {

  @Autowired
  TransactionService service;

  private static CreateTxRequest req(String account, String type, String amount) {
    CreateTxRequest r = new CreateTxRequest();
    r.setAccountNumber(account);
    r.setType(type);
    r.setAmount(new BigDecimal(amount));
    return r;
  }

  @Test
  void debitOk() {
    StepVerifier.create(service.create(req("001-0001", "DEBIT", "100")))
        .assertNext(tx -> assertEquals("OK", tx.getStatus()))
        .verifyComplete();
  }

  @Test
  void riskRejected() {
    // 1600 supera ambos limites (remoto 1200 y legado 1500)
    StepVerifier.create(service.create(req("001-0001", "DEBIT", "1600")))
        .expectErrorMatches(e -> e instanceof BusinessException
            && "risk_rejected".equals(e.getMessage()))
        .verify();
  }

  @Test
  void insufficientFunds() {
    // 001-0002 tiene 800; 1000 pasa el riesgo pero no alcanza el saldo
    StepVerifier.create(service.create(req("001-0002", "DEBIT", "1000")))
        .expectErrorMatches(e -> e instanceof BusinessException
            && "insufficient_funds".equals(e.getMessage()))
        .verify();
  }
}