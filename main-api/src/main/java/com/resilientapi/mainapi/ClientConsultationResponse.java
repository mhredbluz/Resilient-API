package com.resilientapi.mainapi;

public record ClientConsultationResponse(
        String documento,
        String nome,
        String status,
        String origemCenario,
        String mensagem
) {
}
