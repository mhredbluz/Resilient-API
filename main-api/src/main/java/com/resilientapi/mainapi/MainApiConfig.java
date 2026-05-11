package com.resilientapi.mainapi;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import java.time.Duration;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class MainApiConfig {

    private static final Logger log = LoggerFactory.getLogger(MainApiConfig.class);

    @Bean
    public RestClient restClient(RestClient.Builder builder,
                                 @Value("${integration.external-service.base-url}") String baseUrl,
                                 @Value("${integration.external-service.connect-timeout}") Duration connectTimeout,
                                 @Value("${integration.external-service.read-timeout}") Duration readTimeout) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);

        return builder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Bean
    public Executor externalClientExecutor() {
        return Executors.newFixedThreadPool(4);
    }

    @Bean
    public org.springframework.boot.CommandLineRunner resilienceLogging(
            RetryRegistry retryRegistry,
            CircuitBreakerRegistry circuitBreakerRegistry,
            TimeLimiterRegistry timeLimiterRegistry) {
        return args -> {
            retryRegistry.retry("externalClient")
                    .getEventPublisher()
                    .onRetry(event -> log.warn(
                            "Retry acionado: tentativa {} para {} por causa de {}",
                            event.getNumberOfRetryAttempts(),
                            event.getName(),
                            event.getLastThrowable() != null ? event.getLastThrowable().toString() : "motivo nao informado"
                    ));

            circuitBreakerRegistry.circuitBreaker("externalClient")
                    .getEventPublisher()
                    .onStateTransition(event -> log.warn(
                            "CircuitBreaker {} mudou de {} para {}",
                            event.getCircuitBreakerName(),
                            event.getStateTransition().getFromState(),
                            event.getStateTransition().getToState()
                    ))
                    .onError(event -> log.warn(
                            "CircuitBreaker registrou erro em {}: {}",
                            event.getCircuitBreakerName(),
                            event.getThrowable() != null ? event.getThrowable().toString() : "erro nao detalhado"
                    ));

            timeLimiterRegistry.timeLimiter("externalClient")
                    .getEventPublisher()
                    .onTimeout(event -> log.warn("TimeLimiter acionado para {}", event.getTimeLimiterName()));
        };
    }
}
