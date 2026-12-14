package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;

public record InteracaoRequest(
        @NotBlank(message = "Texto da interação é obrigatório")
        String texto
) {
}