package br.edu.ifrn.chamados.dto;

import java.time.Instant;

public record ErroResponse(
        Instant timestamp,
        int status,
        String mensagem,
        String caminho
) {
}
