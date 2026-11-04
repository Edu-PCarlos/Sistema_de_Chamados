package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.Interacao;

import java.time.LocalDateTime;

public record InteracaoResponse(
        Long id,
        String texto,
        LocalDateTime dataHora,
        UsuarioResponse autor
) {

    public static InteracaoResponse from(Interacao interacao) {
        return new InteracaoResponse(
                interacao.getId(),
                interacao.getTexto(),
                interacao.getDataHora(),
                UsuarioResponse.from(interacao.getAutor())
        );
    }
}