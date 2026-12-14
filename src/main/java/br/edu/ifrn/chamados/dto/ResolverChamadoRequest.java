package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;

public record ResolverChamadoRequest(
        @NotBlank(message = "Solução é obrigatória")
        String solucao
) {
}