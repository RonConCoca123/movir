package com.movir.movir.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.movir.movir.model.RiskRule;

public interface RiskRuleRepository extends JpaRepository<RiskRule, Long> {
    Optional<RiskRule> findFirstByCurrency(String currency);
}
