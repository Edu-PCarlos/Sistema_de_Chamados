package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotNull;

public record CancelarChamadoRequest(
        @NotNull(message = "Solicitante é obrigatório")
        Long solicitanteId
) {
}