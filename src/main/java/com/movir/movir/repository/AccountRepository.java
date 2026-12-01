package com.movir.movir.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.movir.movir.model.Account;

import reactor.core.publisher.Mono;

public interface AccountRepository extends ReactiveMongoRepository<Account,String> {
      Mono<Account> findByNumber(String number);
}
