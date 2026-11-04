package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(
        @NotBlank(message = "Nome da categoria é obrigatório")
        @Size(max = 100, message = "Nome da categoria deve ter no máximo 100 caracteres")
        String nome,
        String descricao,
        @NotNull(message = "Setor da categoria é obrigatório")
        Long setorId
) {
}