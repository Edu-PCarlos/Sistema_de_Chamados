package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;

public record CategoriaRequest(
        @NotBlank(message = "Nome da categoria é obrigatório", groups = Criacao.class)
        @Pattern(regexp = ".*\\S.*", message = "Nome da categoria não pode ficar em branco")
        @Size(max = 100, message = "Nome da categoria deve ter no máximo 100 caracteres")
        String nome,
        String descricao,
        @NotNull(message = "Setor da categoria é obrigatório", groups = Criacao.class)
        Long setorId
) {
    public interface Criacao extends Default { }
}