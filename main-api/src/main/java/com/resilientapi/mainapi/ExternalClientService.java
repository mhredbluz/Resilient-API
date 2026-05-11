package com.resilientapi.mainapi;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

@Service
public class ExternalClientService {

    private static final Logger log = LoggerFactory.getLogger(ExternalClientService.class);
    private static final String RESILIENCE_INSTANCE = "externalClient";

    private final RestClient restClient;
    private final Executor externalClientExecutor;

    public ExternalClientService(RestClient restClient, Executor externalClientExecutor) {
        this.restClient = restClient;
        this.externalClientExecutor = externalClientExecutor;
    }

    @Retry(name = RESILIENCE_INSTANCE, fallbackMethod = "fallbackConsultaCliente")
    @CircuitBreaker(name = RESILIENCE_INSTANCE, fallbackMethod = "fallbackConsultaCliente")
    @TimeLimiter(name = RESILIENCE_INSTANCE, fallbackMethod = "fallbackConsultaCliente")
    public CompletableFuture<ClientConsultationResponse> consultaCliente(String documento, String cenario) {
        return CompletableFuture.supplyAsync(() -> executarConsulta(documento, cenario), externalClientExecutor);
    }

    private ClientConsultationResponse executarConsulta(String documento, String cenario) {
        log.info("Consultando cliente {} no servico externo fake", documento);

        FakeClientResponse externalResponse = restClient.get()
                .uri(uriBuilder -> buildUri(uriBuilder, documento, cenario))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(FakeClientResponse.class);

        if (externalResponse == null) {
            throw new IllegalStateException("Servico externo retornou resposta vazia");
        }

        return new ClientConsultationResponse(
                externalResponse.documento(),
                externalResponse.nome(),
                externalResponse.status(),
                externalResponse.cenario(),
                "Consulta realizada com sucesso"
        );
    }

    private CompletableFuture<ClientConsultationResponse> fallbackConsultaCliente(
            String documento,
            String cenario,
            Throwable throwable) {
        log.warn("Fallback acionado para o cliente {} no cenario {}. Motivo: {}",
                documento,
                cenario != null && !cenario.isBlank() ? cenario : "ALEATORIO",
                throwable.toString());

        return CompletableFuture.completedFuture(new ClientConsultationResponse(
                documento,
                "Cliente indisponivel",
                "INDISPONIVEL",
                cenario != null && !cenario.isBlank() ? "FALLBACK_" + cenario.toUpperCase() : "FALLBACK",
                buildFallbackMessage(throwable)
        ));
    }

    private String buildFallbackMessage(Throwable throwable) {
        String exceptionName = throwable.getClass().getSimpleName();
        if ("TimeoutException".equals(exceptionName)) {
            return "Servico externo indisponivel: tempo limite excedido";
        }
        if ("CallNotPermittedException".equals(exceptionName)) {
            return "Servico externo temporariamente bloqueado pelo circuit breaker";
        }

        return "Servico externo indisponivel no momento";
    }

    private java.net.URI buildUri(UriBuilder uriBuilder, String documento, String cenario) {
        UriBuilder builder = uriBuilder.path("/clientes/{documento}");

        if (cenario != null && !cenario.isBlank()) {
            builder.queryParam("cenario", cenario);
        }

        return builder.build(documento);
    }
}
