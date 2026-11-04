package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.UsuarioRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.dto.ChamadoResumoResponse;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.model.StatusChamado;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.SetorRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SetorRepository setorRepository;
    private final ChamadoService chamadoService;

    @Transactional
    public UsuarioResponse criar(UsuarioRequest request) {
        String email = request.email().trim();
        validarEmailDisponivel(email);

        Usuario usuario = new Usuario();
        aplicarDados(usuario, request, email);
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listar(String nome, TipoUsuario tipo, Long setorId, Pageable pageable) {
        String filtro = nome == null ? "" : nome.trim();
        return usuarioRepository.buscarPaginado(filtro, tipo, setorId, pageable)
                .map(UsuarioResponse::from);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(Long id) {
        return UsuarioResponse.from(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResumoResponse> listarChamados(Long usuarioId, StatusChamado status, Pageable pageable) {
        Usuario usuario = buscarEntidade(usuarioId);
        return chamadoService.listarPorUsuario(usuario.getId(), usuario.getTipo(), status, pageable);
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioRequest request) {
        Usuario usuario = buscarEntidade(id);
        String email = request.email().trim();
        if (usuarioRepository.existsByEmailAndIdNot(email, id)) {
            throw new RegraNegocioException("Já existe outro usuário com o e-mail " + email);
        }

        aplicarDados(usuario, request, email);
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    private void aplicarDados(Usuario usuario, UsuarioRequest request, String email) {
        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        usuario.setMatricula(request.matricula().trim());
        usuario.setTipo(request.tipo());
        usuario.setSetor(resolverSetor(request.tipo(), request.setorId()));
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