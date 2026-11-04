package br.edu.ifrn.chamados.repository;

import br.edu.ifrn.chamados.model.Categoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    boolean existsBySetorId(Long setorId);

    @Query(
        value = "SELECT c FROM Categoria c JOIN FETCH c.setor "
            + "WHERE (:nome = '' OR LOWER(c.nome) LIKE LOWER(CONCAT('%', :nome, '%'))) "
            + "AND (:setorId IS NULL OR c.setor.id = :setorId)",
        countQuery = "SELECT COUNT(c) FROM Categoria c "
            + "WHERE (:nome = '' OR LOWER(c.nome) LIKE LOWER(CONCAT('%', :nome, '%'))) "
            + "AND (:setorId IS NULL OR c.setor.id = :setorId)"
    )
    Page<Categoria> buscarPaginado(
        @Param("nome") String nome,
        @Param("setorId") Long setorId,
        Pageable pageable
    );
}
