package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.ChamadoResumoResponse;
import br.edu.ifrn.chamados.model.Chamado;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring", uses = {UsuarioMapper.class, CategoriaMapper.class, InteracaoMapper.class})
public interface ChamadoMapper {

    ChamadoResponse toResponse(Chamado chamado);

    List<ChamadoResponse> toResponses(List<Chamado> chamados);

    @Mapping(target = "categoriaNome", source = "categoria.nome")
    ChamadoResumoResponse toResumo(Chamado chamado);

    List<ChamadoResumoResponse> toResumos(List<Chamado> chamados);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "titulo", source = "titulo", qualifiedByName = "trimChamado")
    @Mapping(target = "descricao", source = "descricao", qualifiedByName = "trimChamado")
    @Mapping(target = "local", source = "local", qualifiedByName = "trimChamado")
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "dataAbertura", ignore = true)
    @Mapping(target = "dataFechamento", ignore = true)
    @Mapping(target = "solucao", ignore = true)
    @Mapping(target = "solicitante", ignore = true)
    @Mapping(target = "categoria", ignore = true)
    @Mapping(target = "tecnico", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    Chamado toEntity(ChamadoRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "titulo", source = "titulo", qualifiedByName = "trimChamado")
    @Mapping(target = "descricao", source = "descricao", qualifiedByName = "trimChamado")
    @Mapping(target = "local", source = "local", qualifiedByName = "trimChamado")
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "dataAbertura", ignore = true)
    @Mapping(target = "dataFechamento", ignore = true)
    @Mapping(target = "solucao", ignore = true)
    @Mapping(target = "solicitante", ignore = true)
    @Mapping(target = "categoria", ignore = true)
    @Mapping(target = "tecnico", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    void atualizar(ChamadoRequest request, @MappingTarget Chamado chamado);

    @Named("trimChamado")
    default String trim(String valor) {
        return valor == null ? null : valor.trim();
    }
}