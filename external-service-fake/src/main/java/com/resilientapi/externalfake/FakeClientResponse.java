package com.resilientapi.externalfake;

public record FakeClientResponse(
        String documento,
        String nome,
        String status,
        String cenario
) {
}
