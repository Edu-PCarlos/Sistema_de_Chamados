package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.UsuarioRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.dto.RegistroRequest;
import br.edu.ifrn.chamados.model.Usuario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring", uses = SetorMapper.class,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface UsuarioMapper {

    UsuarioResponse toResponse(Usuario usuario);

    List<UsuarioResponse> toResponses(List<Usuario> usuarios);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "ativo", ignore = true)
        @Mapping(target = "authorities", ignore = true)
    @Mapping(target = "nome", source = "nome", qualifiedByName = "trimUsuario")
    @Mapping(target = "email", source = "email", qualifiedByName = "trimUsuario")
    @Mapping(target = "matricula", source = "matricula", qualifiedByName = "trimUsuario")
    Usuario toEntity(RegistroRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "ativo", ignore = true)
        @Mapping(target = "authorities", ignore = true)
    @Mapping(target = "nome", source = "nome", qualifiedByName = "trimUsuario")
    @Mapping(target = "email", source = "email", qualifiedByName = "trimUsuario")
    @Mapping(target = "matricula", source = "matricula", qualifiedByName = "trimUsuario")
    Usuario toEntity(UsuarioRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "ativo", ignore = true)
        @Mapping(target = "authorities", ignore = true)
    @Mapping(target = "nome", source = "nome", qualifiedByName = "trimUsuario")
    @Mapping(target = "email", source = "email", qualifiedByName = "trimUsuario")
    @Mapping(target = "matricula", source = "matricula", qualifiedByName = "trimUsuario")
    void atualizar(UsuarioRequest request, @MappingTarget Usuario usuario);

    @Named("trimUsuario")
    default String trim(String valor) {
        return valor == null ? null : valor.trim();
    }
}