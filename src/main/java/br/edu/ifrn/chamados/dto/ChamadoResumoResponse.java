package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.model.Chamado;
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
        UsuarioResponse tecnico
) {

    public static ChamadoResumoResponse from(Chamado chamado) {
        return new ChamadoResumoResponse(
                chamado.getId(),
                chamado.getTitulo(),
                chamado.getDescricao(),
                chamado.getLocal(),
                chamado.getPrioridade(),
                chamado.getStatus(),
                chamado.getDataAbertura(),
                chamado.getDataFechamento(),
                chamado.getSolucao(),
                UsuarioResponse.from(chamado.getSolicitante()),
                CategoriaResponse.from(chamado.getCategoria()),
                chamado.getTecnico() == null ? null : UsuarioResponse.from(chamado.getTecnico())
        );
    }
}