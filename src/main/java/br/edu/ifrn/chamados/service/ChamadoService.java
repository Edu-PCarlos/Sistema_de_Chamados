package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.ChamadoResumoResponse;
import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.exception.FiltroInvalidoException;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.model.Categoria;
import br.edu.ifrn.chamados.model.Chamado;
import br.edu.ifrn.chamados.model.Interacao;
import br.edu.ifrn.chamados.model.Prioridade;
import br.edu.ifrn.chamados.model.StatusChamado;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.CategoriaRepository;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.InteracaoRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ChamadoService {

    private static final LocalDateTime DATA_INICIAL_PADRAO = LocalDate.of(1, 1, 1).atStartOfDay();
    private static final LocalDateTime DATA_FINAL_PADRAO = LocalDate.of(9999, 12, 31).atTime(23, 59, 59);

    private final ChamadoRepository chamadoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
        private final InteracaoRepository interacaoRepository;

    @Transactional
    public ChamadoResponse criar(ChamadoRequest request) {
        Usuario solicitante = usuarioRepository.findById(request.solicitanteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Solicitante não encontrado: " + request.solicitanteId()
                ));
        if (solicitante.getTipo() != TipoUsuario.SOLICITANTE) {
            throw new RegraNegocioException("Apenas usuários do tipo solicitante podem abrir chamados");
        }

        Categoria categoria = categoriaRepository.findById(request.categoriaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Categoria não encontrada: " + request.categoriaId()
                ));

        Chamado chamado = new Chamado();
        chamado.setTitulo(request.titulo().trim());
        chamado.setDescricao(request.descricao().trim());
        chamado.setLocal(request.local().trim());
        chamado.setPrioridade(request.prioridade() == null ? Prioridade.MEDIA : request.prioridade());
        chamado.setStatus(StatusChamado.ABERTO);
        chamado.setDataAbertura(LocalDateTime.now());
        chamado.setSolicitante(solicitante);
        chamado.setCategoria(categoria);
        return ChamadoResponse.from(chamadoRepository.save(chamado));
    }

    @Transactional(readOnly = true)
        public Page<ChamadoResumoResponse> listar(
            StatusChamado status,
            Prioridade prioridade,
            Long setorId,
            Long categoriaId,
            Long solicitanteId,
            Long tecnicoId,
            LocalDate dataInicio,
            LocalDate dataFim,
            Pageable pageable
    ) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new FiltroInvalidoException("dataInicio não pode ser posterior a dataFim");
        }

        LocalDateTime inicio = dataInicio == null ? DATA_INICIAL_PADRAO : dataInicio.atStartOfDay();
        LocalDateTime fimExclusivo = dataFim == null
                ? DATA_FINAL_PADRAO
                : dataFim.plusDays(1).atStartOfDay();

        return chamadoRepository.buscarPaginado(
                        status != null,
                        status == null ? StatusChamado.ABERTO : status,
                        prioridade != null,
                        prioridade == null ? Prioridade.MEDIA : prioridade,
                        setorId != null,
                        setorId == null ? 0L : setorId,
                        categoriaId != null,
                        categoriaId == null ? 0L : categoriaId,
                        solicitanteId != null,
                        solicitanteId == null ? 0L : solicitanteId,
                        tecnicoId != null,
                        tecnicoId == null ? 0L : tecnicoId,
                        dataInicio != null,
                        inicio,
                        dataFim != null,
                        fimExclusivo,
                        pageable
                )
                .map(ChamadoResumoResponse::from);
    }

    @Transactional(readOnly = true)
    public ChamadoResponse buscarPorId(Long id) {
        Chamado chamado = chamadoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chamado não encontrado: " + id));
        return ChamadoResponse.from(chamado);
    }

        @Transactional
        public InteracaoResponse registrarInteracao(Long chamadoId, InteracaoRequest request) {
                Chamado chamado = buscarEntidade(chamadoId);
                validarNaoFinalizado(chamado);
                Usuario autor = buscarUsuario(request.autorId(), "Autor");
                boolean eSolicitante = chamado.getSolicitante().getId().equals(autor.getId());
                boolean eTecnicoAtribuido = chamado.getTecnico() != null
                                && chamado.getTecnico().getId().equals(autor.getId());
                if (!eSolicitante && !eTecnicoAtribuido) {
                        throw new RegraNegocioException(
                                        "Somente o solicitante ou o técnico atribuído podem registrar interações"
                        );
                }

                Interacao interacao = new Interacao();
                interacao.setTexto(request.texto().trim());
                interacao.setDataHora(LocalDateTime.now());
                interacao.setChamado(chamado);
                interacao.setAutor(autor);
                return InteracaoResponse.from(interacaoRepository.save(interacao));
        }

        @Transactional(readOnly = true)
        public Page<ChamadoResumoResponse> listarPorUsuario(
                        Long usuarioId,
                        TipoUsuario tipo,
                        StatusChamado status,
                        Pageable pageable
        ) {
                Long solicitanteId = tipo == TipoUsuario.SOLICITANTE ? usuarioId : null;
                Long tecnicoId = tipo == TipoUsuario.TECNICO ? usuarioId : null;
                return listar(status, null, null, null, solicitanteId, tecnicoId, null, null, pageable);
        }

        @Transactional
        public ChamadoResponse assumir(Long chamadoId, Long tecnicoId) {
                Chamado chamado = buscarEntidade(chamadoId);
                validarNaoFinalizado(chamado);
                Usuario tecnico = buscarUsuario(tecnicoId, "Técnico");
                if (tecnico.getTipo() != TipoUsuario.TECNICO) {
                        throw new RegraNegocioException("Apenas um usuário do tipo técnico pode assumir o chamado");
                }

                validarTransicao(chamado, StatusChamado.EM_ATENDIMENTO);
                Long setorTecnicoId = tecnico.getSetor() == null ? null : tecnico.getSetor().getId();
                Long setorCategoriaId = chamado.getCategoria().getSetor().getId();
                if (!setorCategoriaId.equals(setorTecnicoId)) {
                        throw new RegraNegocioException(
                                        "O técnico deve pertencer ao mesmo setor da categoria do chamado"
                        );
                }

                chamado.setTecnico(tecnico);
                chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
                return ChamadoResponse.from(chamado);
        }

        @Transactional
        public ChamadoResponse resolver(Long chamadoId, Long tecnicoId, String solucao) {
                Chamado chamado = buscarEntidade(chamadoId);
                validarNaoFinalizado(chamado);
                Usuario tecnico = buscarUsuario(tecnicoId, "Técnico");
                if (tecnico.getTipo() != TipoUsuario.TECNICO) {
                        throw new RegraNegocioException("Apenas um usuário do tipo técnico pode resolver o chamado");
                }
                if (chamado.getTecnico() == null || !chamado.getTecnico().getId().equals(tecnicoId)) {
                        throw new RegraNegocioException("Apenas o técnico atribuído pode resolver o chamado");
                }

                validarTransicao(chamado, StatusChamado.RESOLVIDO);
                chamado.setStatus(StatusChamado.RESOLVIDO);
                chamado.setSolucao(solucao.trim());
                chamado.setDataFechamento(LocalDateTime.now());
                return ChamadoResponse.from(chamado);
        }

        @Transactional
        public ChamadoResponse cancelar(Long chamadoId, Long solicitanteId) {
                Chamado chamado = buscarEntidade(chamadoId);
                validarNaoFinalizado(chamado);
                buscarUsuario(solicitanteId, "Solicitante");
                if (!chamado.getSolicitante().getId().equals(solicitanteId)) {
                        throw new RegraNegocioException("Apenas o solicitante do chamado pode cancelá-lo");
                }

                validarTransicao(chamado, StatusChamado.CANCELADO);
                chamado.setStatus(StatusChamado.CANCELADO);
                chamado.setDataFechamento(LocalDateTime.now());
                return ChamadoResponse.from(chamado);
        }

        private void validarTransicao(Chamado chamado, StatusChamado destino) {
                StatusChamado atual = chamado.getStatus();
                if (!atual.podeIrPara(destino)) {
                        throw new RegraNegocioException(
                                        "Transição de " + atual + " para " + destino + " não é permitida"
                        );
                }
        }

        private void validarNaoFinalizado(Chamado chamado) {
                if (chamado.getStatus().estaFinalizado()) {
                        throw new RegraNegocioException(
                                        "Chamados resolvidos ou cancelados não aceitam alterações"
                        );
                }
        }

        private Usuario buscarUsuario(Long id, String tipo) {
                return usuarioRepository.findById(id)
                                .orElseThrow(() -> new RecursoNaoEncontradoException(tipo + " não encontrado: " + id));
        }

        private Chamado buscarEntidade(Long id) {
                return chamadoRepository.findById(id)
                                .orElseThrow(() -> new RecursoNaoEncontradoException("Chamado não encontrado: " + id));
        }
}