package br.edu.ifrn.chamados.repository;

import br.edu.ifrn.chamados.model.Chamado;
import br.edu.ifrn.chamados.model.Prioridade;
import br.edu.ifrn.chamados.model.StatusChamado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ChamadoRepository extends JpaRepository<Chamado, Long> {

    boolean existsByCategoriaId(Long categoriaId);

    boolean existsByCategoriaSetorId(Long setorId);

        @Query(
            value = "SELECT DISTINCT c FROM Chamado c "
                + "JOIN FETCH c.solicitante "
                + "JOIN FETCH c.categoria categoria "
                + "JOIN FETCH categoria.setor "
                + "LEFT JOIN FETCH c.tecnico "
                + "WHERE (:filtrarStatus = false OR c.status = :status) "
                + "AND (:filtrarPrioridade = false OR c.prioridade = :prioridade) "
                + "AND (:filtrarSetor = false OR categoria.setor.id = :setorId) "
                + "AND (:filtrarCategoria = false OR categoria.id = :categoriaId) "
                + "AND (:filtrarSolicitante = false OR c.solicitante.id = :solicitanteId) "
                + "AND (:filtrarTecnico = false OR c.tecnico.id = :tecnicoId) "
                + "AND (:filtrarDataInicio = false OR c.dataAbertura >= :dataInicio) "
                + "AND (:filtrarDataFim = false OR c.dataAbertura < :dataFimExclusiva)",
            countQuery = "SELECT COUNT(c) FROM Chamado c "
                + "JOIN c.categoria categoria "
                + "WHERE (:filtrarStatus = false OR c.status = :status) "
                + "AND (:filtrarPrioridade = false OR c.prioridade = :prioridade) "
                + "AND (:filtrarSetor = false OR categoria.setor.id = :setorId) "
                + "AND (:filtrarCategoria = false OR categoria.id = :categoriaId) "
                + "AND (:filtrarSolicitante = false OR c.solicitante.id = :solicitanteId) "
                + "AND (:filtrarTecnico = false OR c.tecnico.id = :tecnicoId) "
                + "AND (:filtrarDataInicio = false OR c.dataAbertura >= :dataInicio) "
                + "AND (:filtrarDataFim = false OR c.dataAbertura < :dataFimExclusiva)"
        )
        Page<Chamado> buscarPaginado(
            @Param("filtrarStatus") boolean filtrarStatus,
            @Param("status") StatusChamado status,
            @Param("filtrarPrioridade") boolean filtrarPrioridade,
            @Param("prioridade") Prioridade prioridade,
            @Param("filtrarSetor") boolean filtrarSetor,
            @Param("setorId") Long setorId,
            @Param("filtrarCategoria") boolean filtrarCategoria,
            @Param("categoriaId") Long categoriaId,
            @Param("filtrarSolicitante") boolean filtrarSolicitante,
            @Param("solicitanteId") Long solicitanteId,
            @Param("filtrarTecnico") boolean filtrarTecnico,
            @Param("tecnicoId") Long tecnicoId,
            @Param("filtrarDataInicio") boolean filtrarDataInicio,
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("filtrarDataFim") boolean filtrarDataFim,
            @Param("dataFimExclusiva") LocalDateTime dataFimExclusiva,
            Pageable pageable
        );
}
