package com.movir.movir.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/** WebClient hacia el servicio remoto de riesgo (simulado en /mock/risk). */
@Configuration
public class WebClientCfg {

  @Bean
  public WebClient riskWebClient(@Value("${risk.base-url}") String baseUrl) {
    return WebClient.builder().baseUrl(baseUrl).build();
  }
}