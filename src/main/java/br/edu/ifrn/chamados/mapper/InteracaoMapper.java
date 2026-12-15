package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.model.Interacao;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring")
public interface InteracaoMapper {

    @Mapping(target = "autorNome", source = "autor.nome")
    InteracaoResponse toResponse(Interacao interacao);

    List<InteracaoResponse> toResponseList(List<Interacao> interacoes);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "texto", source = "texto", qualifiedByName = "trimInteracao")
    @Mapping(target = "dataHora", ignore = true)
    @Mapping(target = "chamado", ignore = true)
    @Mapping(target = "autor", ignore = true)
    Interacao toEntity(InteracaoRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "texto", source = "texto", qualifiedByName = "trimInteracao")
    @Mapping(target = "dataHora", ignore = true)
    @Mapping(target = "chamado", ignore = true)
    @Mapping(target = "autor", ignore = true)
    void atualizar(InteracaoRequest request, @MappingTarget Interacao interacao);

    @Named("trimInteracao")
    default String trim(String valor) {
        return valor == null ? null : valor.trim();
    }
}