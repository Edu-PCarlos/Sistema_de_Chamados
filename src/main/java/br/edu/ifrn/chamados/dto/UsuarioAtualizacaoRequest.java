package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UsuarioAtualizacaoRequest(
        @Pattern(regexp = ".*\\S.*", message = "Nome não pode ficar em branco")
        String nome,
        @Pattern(regexp = ".*\\S.*", message = "Matrícula não pode ficar em branco")
        String matricula,
        Long setorId,
        @Size(min = 8, message = "Senha deve ter ao menos 8 caracteres")
        String senha
) { }