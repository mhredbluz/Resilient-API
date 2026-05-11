package com.resilientapi.externalfake;

import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FakeClientService {

    private static final Logger log = LoggerFactory.getLogger(FakeClientService.class);

    public FakeClientResponse buscarCliente(String documento, String cenarioParam) {
        Scenario scenario = Scenario.from(cenarioParam).orElseGet(this::randomScenario);

        log.info("Recebida consulta do cliente {} com cenario {}", documento, scenario.name());

        return switch (scenario) {
            case SUCCESS -> successResponse(documento, scenario);
            case SLOW -> slowResponse(documento, scenario);
            case ERROR -> errorResponse(documento, scenario);
        };
    }

    private Scenario randomScenario() {
        int value = ThreadLocalRandom.current().nextInt(100);
        if (value < 60) {
            return Scenario.SUCCESS;
        }
        if (value < 85) {
            return Scenario.SLOW;
        }
        return Scenario.ERROR;
    }

    private FakeClientResponse successResponse(String documento, Scenario scenario) {
        log.info("Servico fake respondeu com sucesso para o cliente {}", documento);
        return new FakeClientResponse(documento, "Cliente " + documento, "ATIVO", scenario.name());
    }

    private FakeClientResponse slowResponse(String documento, Scenario scenario) {
        log.warn("Servico fake entrou em lentidao simulada para o cliente {}", documento);
        try {
            Thread.sleep(4000);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Thread interrompida durante simulacao de lentidao", ex);
        }

        log.info("Servico fake concluiu resposta lenta para o cliente {}", documento);
        return new FakeClientResponse(documento, "Cliente " + documento, "ATIVO", scenario.name());
    }

    private FakeClientResponse errorResponse(String documento, Scenario scenario) {
        log.error("Servico fake respondeu com erro para o cliente {}", documento);
        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Servico fake indisponivel para o cliente %s no cenario %s".formatted(documento, scenario.name())
        );
    }
}
