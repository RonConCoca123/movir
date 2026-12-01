package com.movir.movir.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.movir.movir.model.Transaction;

import reactor.core.publisher.Flux;

public interface TransactionRepository extends ReactiveMongoRepository<Transaction, String> {
    Flux<Transaction> findByAccountIdOrderByTimestampDesc(String accountId);
}
