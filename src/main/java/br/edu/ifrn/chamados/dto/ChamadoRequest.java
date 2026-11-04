package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.Prioridade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChamadoRequest(
        @NotBlank(message = "Título é obrigatório")
        @Size(max = 200, message = "Título deve ter no máximo 200 caracteres")
        String titulo,
        @NotBlank(message = "Descrição é obrigatória")
        String descricao,
        @NotBlank(message = "Local é obrigatório")
        @Size(max = 200, message = "Local deve ter no máximo 200 caracteres")
        String local,
        Prioridade prioridade,
        @NotNull(message = "Solicitante é obrigatório")
        Long solicitanteId,
        @NotNull(message = "Categoria é obrigatória")
        Long categoriaId
) {
}