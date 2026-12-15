package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.SetorRequest;
import br.edu.ifrn.chamados.dto.SetorResponse;
import br.edu.ifrn.chamados.model.Setor;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SetorMapper {

    SetorResponse toResponse(Setor setor);

    List<SetorResponse> toResponseList(List<Setor> setores);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categorias", ignore = true)
    @Mapping(target = "tecnicos", ignore = true)
    @Mapping(target = "nome", source = "nome", qualifiedByName = "trimSetor")
    @Mapping(target = "sigla", source = "sigla", qualifiedByName = "trimSetor")
    Setor toEntity(SetorRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categorias", ignore = true)
    @Mapping(target = "tecnicos", ignore = true)
    @Mapping(target = "nome", source = "nome", qualifiedByName = "trimSetor")
    @Mapping(target = "sigla", source = "sigla", qualifiedByName = "trimSetor")
    void atualizar(SetorRequest request, @MappingTarget Setor setor);

    @Named("trimSetor")
    default String trim(String valor) {
        return valor == null ? null : valor.trim();
    }
}