package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.UsuarioRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.dto.ChamadoResumoResponse;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.mapper.UsuarioMapper;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.model.StatusChamado;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.SetorRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SetorRepository setorRepository;
    private final ChamadoService chamadoService;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UsuarioResponse criar(UsuarioRequest request) {
        if (request.tipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("O cadastro administrativo é exclusivo para técnicos");
        }
        String email = request.email().trim();
        validarEmailDisponivel(email);
        if (request.senha() == null || request.senha().isBlank()) {
            throw new RegraNegocioException("Senha é obrigatória para cadastrar um técnico");
        }

        Usuario usuario = usuarioMapper.toEntity(request);
        usuario.setSenha(passwordEncoder.encode(request.senha()));
        usuario.setAtivo(true);
        usuario.setSetor(resolverSetor(request.tipo(), request.setorId()));
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listar(String nome, TipoUsuario tipo, Long setorId, Pageable pageable) {
        String filtro = nome == null ? "" : nome.trim();
        return usuarioRepository.buscarPaginado(filtro, tipo, setorId, pageable)
            .map(usuarioMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(Long id) {
        return usuarioMapper.toResponse(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResumoResponse> listarChamados(
            Long usuarioId,
            StatusChamado status,
            Pageable pageable,
            String emailAutenticado
    ) {
        return chamadoService.listarPorUsuario(usuarioId, status, pageable, emailAutenticado);
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioRequest request) {
        Usuario usuario = buscarEntidade(id);
        if (usuario.getTipo() != TipoUsuario.TECNICO || request.tipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("A edição administrativa é exclusiva para técnicos");
        }
        String email = request.email().trim();
        if (usuarioRepository.existsByEmailAndIdNot(email, id)) {
            throw new RegraNegocioException("Já existe outro usuário com o e-mail " + email);
        }

        usuarioMapper.atualizar(request, usuario);
        usuario.setSetor(resolverSetor(request.tipo(), request.setorId()));
        if (request.senha() != null && !request.senha().isBlank()) {
            usuario.setSenha(passwordEncoder.encode(request.senha()));
        }
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse desativar(Long id) {
        Usuario usuario = buscarEntidade(id);
        if (usuario.getTipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("Somente técnicos podem ser desativados por esta operação");
        }
        usuario.setAtivo(false);
        return usuarioMapper.toResponse(usuario);
    }

    private Setor resolverSetor(TipoUsuario tipo, Long setorId) {
        if (tipo == TipoUsuario.SOLICITANTE) {
            return null;
        }
        if (setorId == null) {
            throw new RegraNegocioException("Setor é obrigatório para usuário do tipo técnico");
        }
        return setorRepository.findById(setorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Setor não encontrado: " + setorId));
    }

    private void validarEmailDisponivel(String email) {
        if (usuarioRepository.existsByEmail(email)) {
            throw new RegraNegocioException("Já existe um usuário com o e-mail " + email);
        }
    }

    private Usuario buscarEntidade(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + id));
    }
}