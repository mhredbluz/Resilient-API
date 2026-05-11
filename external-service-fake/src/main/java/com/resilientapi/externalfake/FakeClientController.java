package com.resilientapi.externalfake;

import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
public class FakeClientController {

    private final FakeClientService fakeClientService;

    public FakeClientController(FakeClientService fakeClientService) {
        this.fakeClientService = fakeClientService;
    }

    @GetMapping("/clientes/{documento}")
    public FakeClientResponse buscarCliente(@PathVariable("documento") @NotBlank String documento,
                                            @RequestParam(name = "cenario", required = false) String cenario) {
        return fakeClientService.buscarCliente(documento, cenario);
    }
}
