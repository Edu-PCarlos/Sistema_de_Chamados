package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.ChamadoResumoResponse;
import br.edu.ifrn.chamados.dto.UsuarioAtualizacaoRequest;
import br.edu.ifrn.chamados.dto.UsuarioRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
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
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse criar(UsuarioRequest request) {
        String email = request.email().trim().toLowerCase();
        validarEmailDisponivel(email);

        Usuario usuario = usuarioMapper.toEntity(request);
        usuario.setEmail(email);
        usuario.setSenha(passwordEncoder.encode(request.senha()));
        usuario.setTipo(TipoUsuario.TECNICO);
        usuario.setAtivo(true);
        usuario.setSetor(buscarSetor(request.setorId()));
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public Page<UsuarioResponse> listar(String nome, TipoUsuario tipo, Long setorId, Boolean ativo, Pageable pageable) {
        String filtro = nome == null ? "" : nome.trim();
        return usuarioRepository.buscarPaginado(filtro, tipo, setorId, ativo, pageable)
                .map(usuarioMapper::toResponse);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse buscarPorId(Long id) {
        return usuarioMapper.toResponse(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse me(Usuario usuarioAutenticado) {
        return usuarioMapper.toResponse(buscarEntidade(usuarioAutenticado.getId()));
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResumoResponse> listarChamados(
            Long usuarioId,
            StatusChamado status,
            Pageable pageable,
            Usuario usuarioAutenticado
    ) {
        return chamadoService.listarPorUsuario(usuarioId, status, pageable, usuarioAutenticado);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse atualizar(Long id, UsuarioAtualizacaoRequest request) {
        Usuario usuario = buscarEntidade(id);
        if (usuario.getTipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("A edição administrativa é exclusiva para técnicos");
        }

        usuarioMapper.atualizar(request, usuario);
        if (request.setorId() != null) {
            usuario.setSetor(buscarSetor(request.setorId()));
        }
        if (request.senha() != null) {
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

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse ativar(Long id) {
        Usuario usuario = buscarEntidade(id);
        if (usuario.getTipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("Somente técnicos podem ser ativados por esta operação");
        }
        usuario.setAtivo(true);
        return usuarioMapper.toResponse(usuario);
    }

    private void validarEmailDisponivel(String email) {
        if (usuarioRepository.existsByEmail(email)) {
            throw new RegraNegocioException("Já existe um usuário com o e-mail " + email);
        }
    }

    private Setor buscarSetor(Long setorId) {
        return setorRepository.findById(setorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Setor não encontrado: " + setorId));
    }

    private Usuario buscarEntidade(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + id));
    }
}