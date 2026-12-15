package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.groups.Default;

public record SetorRequest(
        @NotBlank(message = "Nome do setor é obrigatório", groups = Criacao.class)
        @Pattern(regexp = ".*\\S.*", message = "Nome do setor não pode ficar em branco")
        String nome,
        @NotBlank(message = "Sigla do setor é obrigatória", groups = Criacao.class)
        @Pattern(regexp = ".*\\S.*", message = "Sigla do setor não pode ficar em branco")
        String sigla
) {
    public interface Criacao extends Default { }
}