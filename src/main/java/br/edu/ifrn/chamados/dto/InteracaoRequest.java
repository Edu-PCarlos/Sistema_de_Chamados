package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InteracaoRequest(
        @NotNull(message = "Autor é obrigatório")
        Long autorId,
        @NotBlank(message = "Texto da interação é obrigatório")
        String texto
) {
}