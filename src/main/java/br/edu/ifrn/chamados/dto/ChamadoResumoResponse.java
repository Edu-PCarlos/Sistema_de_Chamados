package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.Prioridade;
import br.edu.ifrn.chamados.model.StatusChamado;

import java.time.LocalDateTime;

public record ChamadoResumoResponse(
        Long id,
        String titulo,
        String descricao,
        String local,
        Prioridade prioridade,
        StatusChamado status,
        LocalDateTime dataAbertura,
        LocalDateTime dataFechamento,
        String solucao,
        UsuarioResponse solicitante,
        CategoriaResponse categoria,
        String categoriaNome,
        UsuarioResponse tecnico
    ) { }