package com.resilientapi.mainapi;

import jakarta.validation.constraints.NotBlank;
import java.util.concurrent.CompletableFuture;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
public class ClientConsultationController {

    private final ExternalClientService externalClientService;

    public ClientConsultationController(ExternalClientService externalClientService) {
        this.externalClientService = externalClientService;
    }

    @GetMapping("/consulta-cliente")
    public CompletableFuture<ClientConsultationResponse> consultaCliente(
            @RequestParam("documento") @NotBlank String documento,
            @RequestParam(name = "cenario", required = false) String cenario) {
        return externalClientService.consultaCliente(documento, cenario);
    }
}
