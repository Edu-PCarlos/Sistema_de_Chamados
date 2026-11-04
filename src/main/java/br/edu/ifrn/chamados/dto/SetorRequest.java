package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;

public record SetorRequest(
        @NotBlank(message = "Nome do setor é obrigatório")
        String nome,
        @NotBlank(message = "Sigla do setor é obrigatória")
        String sigla
) {
}