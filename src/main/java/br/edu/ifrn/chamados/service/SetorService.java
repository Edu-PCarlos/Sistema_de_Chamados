package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.SetorRequest;
import br.edu.ifrn.chamados.dto.SetorResponse;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.mapper.SetorMapper;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.repository.CategoriaRepository;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.SetorRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SetorService {

    private final SetorRepository setorRepository;
    private final CategoriaRepository categoriaRepository;
    private final ChamadoRepository chamadoRepository;
    private final UsuarioRepository usuarioRepository;
    private final SetorMapper setorMapper;

    @Transactional
    public SetorResponse criar(SetorRequest request) {
        String sigla = request.sigla().trim();
        if (setorRepository.existsBySigla(sigla)) {
            throw new RegraNegocioException("Já existe um setor com a sigla " + sigla);
        }

        Setor setor = setorMapper.toEntity(request);
        return setorMapper.toResponse(setorRepository.save(setor));
    }

    @Transactional(readOnly = true)
    public Page<SetorResponse> listar(String nome, Pageable pageable) {
        String filtro = nome == null ? "" : nome.trim();
        return setorRepository.buscarPorNome(filtro, pageable).map(setorMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public SetorResponse buscarPorId(Long id) {
        return setorMapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public SetorResponse atualizar(Long id, SetorRequest request) {
        Setor setor = buscarEntidade(id);
        String sigla = request.sigla() == null ? null : request.sigla().trim();
        if (sigla != null && setorRepository.existsBySiglaAndIdNot(sigla, id)) {
            throw new RegraNegocioException("Já existe outro setor com a sigla " + sigla);
        }

        setorMapper.atualizar(request, setor);
        return setorMapper.toResponse(setorRepository.save(setor));
    }

    @Transactional
    public void excluir(Long id) {
        Setor setor = buscarEntidade(id);

        if (chamadoRepository.existsByCategoriaSetorId(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir o setor: existem chamados vinculados às suas categorias"
            );
        }
        if (categoriaRepository.existsBySetorId(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir o setor: remova primeiro as categorias vinculadas"
            );
        }
        if (usuarioRepository.existsBySetorId(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir o setor: existem usuários vinculados a ele"
            );
        }

        setorRepository.delete(setor);
    }

    private Setor buscarEntidade(Long id) {
        return setorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Setor não encontrado: " + id));
    }
}