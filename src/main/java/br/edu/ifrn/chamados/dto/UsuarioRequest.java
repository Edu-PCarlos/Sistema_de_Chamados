package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.TipoUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @NotBlank(message = "Nome do usuário é obrigatório")
        String nome,
        @NotBlank(message = "E-mail é obrigatório")
        @Email(message = "E-mail inválido")
        String email,
        @NotBlank(message = "Matrícula é obrigatória")
        String matricula,
        @NotNull(message = "Tipo do usuário é obrigatório")
        TipoUsuario tipo,
        Long setorId,
        @Size(min = 8, message = "Senha deve ter ao menos 8 caracteres")
        String senha
) {
}