package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.exception.AcessoNegadoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.ChamadoMapper;
import br.edu.ifrn.chamados.mapper.InteracaoMapper;
import br.edu.ifrn.chamados.model.Categoria;
import br.edu.ifrn.chamados.model.Chamado;
import br.edu.ifrn.chamados.model.Setor;
import br.edu.ifrn.chamados.model.StatusChamado;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.CategoriaRepository;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.InteracaoRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChamadoServiceTest {

    @Mock
    private ChamadoRepository chamadoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private InteracaoRepository interacaoRepository;

    @Mock
    private ChamadoMapper chamadoMapper;

    @Mock
    private InteracaoMapper interacaoMapper;

    @InjectMocks
    private ChamadoService chamadoService;

    private Usuario solicitante;
    private Chamado chamado;

    @BeforeEach
    void configurarChamado() {
        solicitante = new Usuario();
        solicitante.setId(1L);
        solicitante.setTipo(TipoUsuario.SOLICITANTE);

        chamado = new Chamado();
        chamado.setId(10L);
        chamado.setStatus(StatusChamado.ABERTO);
        chamado.setSolicitante(solicitante);
        when(chamadoRepository.findById(10L)).thenReturn(Optional.of(chamado));
    }

    @Test
    void solicitanteNaoPodeConsultarChamadoDeOutraPessoa() {
        Usuario outroSolicitante = new Usuario();
        outroSolicitante.setId(2L);
        outroSolicitante.setTipo(TipoUsuario.SOLICITANTE);

        assertThrows(AcessoNegadoException.class,
                () -> chamadoService.buscarPorId(10L, outroSolicitante));
    }

    @Test
    void tecnicoNaoPodeConsultarChamadoDeOutroSetor() {
        Setor setorDoChamado = new Setor();
        setorDoChamado.setId(3L);
        Categoria categoria = new Categoria();
        categoria.setSetor(setorDoChamado);
        chamado.setCategoria(categoria);

        Setor setorDoTecnico = new Setor();
        setorDoTecnico.setId(4L);
        Usuario tecnico = new Usuario();
        tecnico.setId(5L);
        tecnico.setTipo(TipoUsuario.TECNICO);
        tecnico.setSetor(setorDoTecnico);

        assertThrows(AcessoNegadoException.class,
                () -> chamadoService.buscarPorId(10L, tecnico));
    }

    @Test
    void solicitanteNaoPodeCancelarChamadoEmAtendimento() {
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);

        assertThrows(RegraNegocioException.class,
                () -> chamadoService.cancelar(10L, solicitante));
    }
}