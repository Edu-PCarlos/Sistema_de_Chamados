package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.CategoriaRequest;
import br.edu.ifrn.chamados.dto.CategoriaResponse;
import br.edu.ifrn.chamados.model.Categoria;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring", uses = SetorMapper.class,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface CategoriaMapper {

    CategoriaResponse toResponse(Categoria categoria);

    List<CategoriaResponse> toResponses(List<Categoria> categorias);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "nome", source = "nome", qualifiedByName = "trimCategoria")
    Categoria toEntity(CategoriaRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "nome", source = "nome", qualifiedByName = "trimCategoria")
    void atualizar(CategoriaRequest request, @MappingTarget Categoria categoria);

    @Named("trimCategoria")
    default String trim(String valor) {
        return valor == null ? null : valor.trim();
    }
}