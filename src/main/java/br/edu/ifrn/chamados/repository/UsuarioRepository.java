package br.edu.ifrn.chamados.repository;

import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.model.TipoUsuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @EntityGraph(attributePaths = "setor")
    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsBySetorId(Long setorId);

    @Query(
            value = "SELECT DISTINCT u FROM Usuario u LEFT JOIN FETCH u.setor "
                    + "WHERE (:nome = '' OR LOWER(u.nome) LIKE LOWER(CONCAT('%', :nome, '%'))) "
                    + "AND (:tipo IS NULL OR u.tipo = :tipo) "
                    + "AND (:setorId IS NULL OR u.setor.id = :setorId) "
                    + "AND (:ativo IS NULL OR u.ativo = :ativo)",
            countQuery = "SELECT COUNT(u) FROM Usuario u "
                    + "WHERE (:nome = '' OR LOWER(u.nome) LIKE LOWER(CONCAT('%', :nome, '%'))) "
                    + "AND (:tipo IS NULL OR u.tipo = :tipo) "
                    + "AND (:setorId IS NULL OR u.setor.id = :setorId) "
                    + "AND (:ativo IS NULL OR u.ativo = :ativo)"
    )
        Page<Usuario> buscarPaginado(
            @Param("nome") String nome,
            @Param("tipo") TipoUsuario tipo,
            @Param("setorId") Long setorId,
            @Param("ativo") Boolean ativo,
            Pageable pageable
        );
}
