package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.Prioridade;
import br.edu.ifrn.chamados.model.StatusChamado;

import java.time.LocalDateTime;
import java.util.List;

public record ChamadoResponse(
        Long id,
        String titulo,
        String descricao,
        String local,
        Prioridade prioridade,
        StatusChamado status,
        LocalDateTime dataAbertura,
        LocalDateTime dataFechamento,
        String solucao,
        String categoriaNome,
        String setorSigla,
        String solicitanteNome,
        String tecnicoNome,
        List<InteracaoResponse> interacoes
) { }