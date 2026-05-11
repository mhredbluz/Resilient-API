package com.resilientapi.mainapi;

public record FakeClientResponse(
        String documento,
        String nome,
        String status,
        String cenario
) {
}
