package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotNull;

public record AssumirChamadoRequest(
        @NotNull(message = "Técnico é obrigatório")
        Long tecnicoId
) {
}