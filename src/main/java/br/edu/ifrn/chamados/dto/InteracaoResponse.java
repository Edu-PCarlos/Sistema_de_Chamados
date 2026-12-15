package br.edu.ifrn.chamados.dto;

import java.time.LocalDateTime;

public record InteracaoResponse(
        Long id,
        String autorNome,
        String texto,
        LocalDateTime dataHora
    ) { }