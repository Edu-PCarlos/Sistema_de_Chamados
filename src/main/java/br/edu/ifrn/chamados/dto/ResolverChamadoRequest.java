package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ResolverChamadoRequest(
        @NotNull(message = "Técnico é obrigatório")
        Long tecnicoId,
        @NotBlank(message = "Solução é obrigatória")
        String solucao
) {
}