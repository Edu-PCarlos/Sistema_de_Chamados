package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.ChamadoResumoResponse;
import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.exception.AcessoNegadoException;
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
import br.edu.ifrn.chamados.mapper.ChamadoMapper;
import br.edu.ifrn.chamados.mapper.InteracaoMapper;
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
        private final ChamadoMapper chamadoMapper;
        private final InteracaoMapper interacaoMapper;

    @Transactional
        public ChamadoResponse criar(ChamadoRequest request, String emailAutenticado) {
                Usuario solicitante = buscarUsuarioAutenticado(emailAutenticado);
                exigirPerfil(solicitante, TipoUsuario.SOLICITANTE);

                Categoria categoria = categoriaRepository.findById(request.categoriaId())
                                .orElseThrow(() -> new RecursoNaoEncontradoException(
                                                "Categoria não encontrada: " + request.categoriaId()
                                ));

                Chamado chamado = chamadoMapper.toEntity(request);
                chamado.setPrioridade(request.prioridade() == null ? Prioridade.MEDIA : request.prioridade());
                chamado.setStatus(StatusChamado.ABERTO);
                chamado.setDataAbertura(LocalDateTime.now());
                chamado.setSolicitante(solicitante);
                chamado.setCategoria(categoria);
                return chamadoMapper.toResponse(chamadoRepository.save(chamado));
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
                        Pageable pageable,
                        String emailAutenticado
        ) {
                Usuario ator = buscarUsuarioAutenticado(emailAutenticado);
                if (ator.getTipo() == TipoUsuario.SOLICITANTE) {
                        if (solicitanteId != null && !solicitanteId.equals(ator.getId())) {
                                throw new AcessoNegadoException("Solicitantes só podem consultar os próprios chamados");
                        }
                        solicitanteId = ator.getId();
                } else if (ator.getTipo() == TipoUsuario.TECNICO) {
                        Long setorDoTecnico = ator.getSetor() == null ? null : ator.getSetor().getId();
                        if (setorDoTecnico == null || (setorId != null && !setorId.equals(setorDoTecnico))) {
                                throw new AcessoNegadoException("Técnicos só podem consultar chamados do próprio setor");
                        }
                        setorId = setorDoTecnico;
                }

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
                                .map(chamadoMapper::toResumo);
        }

        @Transactional(readOnly = true)
        public ChamadoResponse buscarPorId(Long id, String emailAutenticado) {
                Chamado chamado = buscarEntidade(id);
                validarAcessoChamado(chamado, buscarUsuarioAutenticado(emailAutenticado));
                return chamadoMapper.toResponse(chamado);
        }

        @Transactional
        public InteracaoResponse registrarInteracao(Long chamadoId, InteracaoRequest request, String emailAutenticado) {
                Chamado chamado = buscarEntidade(chamadoId);
                Usuario autor = buscarUsuarioAutenticado(emailAutenticado);
                validarAcessoChamado(chamado, autor);
                validarNaoFinalizado(chamado);

                if (autor.getTipo() == TipoUsuario.TECNICO
                                && (chamado.getTecnico() == null || !chamado.getTecnico().getId().equals(autor.getId()))) {
                        throw new AcessoNegadoException("Somente o técnico atribuído pode interagir neste chamado");
                }
                if (autor.getTipo() != TipoUsuario.TECNICO && autor.getTipo() != TipoUsuario.SOLICITANTE) {
                        throw new AcessoNegadoException("Este perfil não pode registrar interações");
        }

                Interacao interacao = interacaoMapper.toEntity(request);
                interacao.setDataHora(LocalDateTime.now());
                interacao.setChamado(chamado);
                interacao.setAutor(autor);
                return interacaoMapper.toResponse(interacaoRepository.save(interacao));
    }

        @Transactional(readOnly = true)
        public Page<ChamadoResumoResponse> listarPorUsuario(
                        Long usuarioId,
                        StatusChamado status,
                        Pageable pageable,
                        String emailAutenticado
        ) {
                Usuario ator = buscarUsuarioAutenticado(emailAutenticado);
                Usuario alvo = buscarUsuario(usuarioId, "Usuário");
                if (ator.getTipo() != TipoUsuario.ADMIN && !ator.getId().equals(alvo.getId())) {
                        throw new AcessoNegadoException("Usuários só podem consultar os chamados da própria conta");
                }
                if (alvo.getTipo() == TipoUsuario.ADMIN) {
                        throw new RegraNegocioException("Administradores não possuem chamados como solicitante ou técnico");
                }
                Long solicitanteId = alvo.getTipo() == TipoUsuario.SOLICITANTE ? alvo.getId() : null;
                Long tecnicoId = alvo.getTipo() == TipoUsuario.TECNICO ? alvo.getId() : null;
                return listar(status, null, null, null, solicitanteId, tecnicoId, null, null, pageable, emailAutenticado);
        }

        @Transactional
        public ChamadoResponse assumir(Long chamadoId, String emailAutenticado) {
                Chamado chamado = buscarEntidade(chamadoId);
                Usuario tecnico = buscarUsuarioAutenticado(emailAutenticado);
                exigirPerfil(tecnico, TipoUsuario.TECNICO);
                validarAcessoChamado(chamado, tecnico);
                if (chamado.getStatus() != StatusChamado.ABERTO) {
                        throw new RegraNegocioException("Somente chamados ABERTO podem ser assumidos");
                }

                validarTransicao(chamado, StatusChamado.EM_ATENDIMENTO);
                chamado.setTecnico(tecnico);
                chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
                return chamadoMapper.toResponse(chamado);
        }

        @Transactional
        public ChamadoResponse resolver(Long chamadoId, String solucao, String emailAutenticado) {
                Chamado chamado = buscarEntidade(chamadoId);
                Usuario tecnico = buscarUsuarioAutenticado(emailAutenticado);
                exigirPerfil(tecnico, TipoUsuario.TECNICO);
                validarAcessoChamado(chamado, tecnico);
                validarNaoFinalizado(chamado);
                if (chamado.getTecnico() == null || !chamado.getTecnico().getId().equals(tecnico.getId())) {
                        throw new AcessoNegadoException("Apenas o técnico atribuído pode resolver o chamado");
                }

                validarTransicao(chamado, StatusChamado.RESOLVIDO);
                chamado.setStatus(StatusChamado.RESOLVIDO);
                chamado.setSolucao(solucao.trim());
                chamado.setDataFechamento(LocalDateTime.now());
                return chamadoMapper.toResponse(chamado);
        }

        @Transactional
        public ChamadoResponse cancelar(Long chamadoId, String emailAutenticado) {
                Chamado chamado = buscarEntidade(chamadoId);
                Usuario solicitante = buscarUsuarioAutenticado(emailAutenticado);
                exigirPerfil(solicitante, TipoUsuario.SOLICITANTE);
                validarAcessoChamado(chamado, solicitante);
                validarNaoFinalizado(chamado);

                validarTransicao(chamado, StatusChamado.CANCELADO);
                chamado.setStatus(StatusChamado.CANCELADO);
                chamado.setDataFechamento(LocalDateTime.now());
                return chamadoMapper.toResponse(chamado);
        }

        private void validarTransicao(Chamado chamado, StatusChamado destino) {
                StatusChamado atual = chamado.getStatus();
                if (!atual.podeIrPara(destino)) {
                        throw new RegraNegocioException("Transição de " + atual + " para " + destino + " não é permitida");
                }
        }

        private void validarNaoFinalizado(Chamado chamado) {
                if (chamado.getStatus().estaFinalizado()) {
                        throw new RegraNegocioException("Chamados resolvidos ou cancelados não aceitam alterações");
                }
        }

        private void validarAcessoChamado(Chamado chamado, Usuario ator) {
                if (ator.getTipo() == TipoUsuario.ADMIN) {
                        return;
                }
                if (ator.getTipo() == TipoUsuario.SOLICITANTE
                                && chamado.getSolicitante().getId().equals(ator.getId())) {
                        return;
                }
                if (ator.getTipo() == TipoUsuario.TECNICO
                                && ator.getSetor() != null
                                && chamado.getCategoria().getSetor().getId().equals(ator.getSetor().getId())) {
                        return;
                }
                throw new AcessoNegadoException("Você não tem acesso a este chamado");
        }

        private void exigirPerfil(Usuario usuario, TipoUsuario perfil) {
                if (usuario.getTipo() != perfil) {
                        throw new AcessoNegadoException("Esta operação não está disponível para o seu perfil");
                }
        }

        private Usuario buscarUsuarioAutenticado(String email) {
                return usuarioRepository.findByEmail(email)
                                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário autenticado não encontrado"));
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