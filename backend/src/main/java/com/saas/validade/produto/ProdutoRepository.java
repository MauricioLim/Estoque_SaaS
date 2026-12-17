package com.saas.validade.produto;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    Optional<Produto> findByIdAndEmpresaId(Long id, Long empresaId);

    Optional<Produto> findByEmpresaIdAndCodigoBarrasAndAtivoTrue(Long empresaId, String codigoBarras);

    boolean existsByEmpresaIdAndCodigoBarrasAndAtivoTrue(Long empresaId, String codigoBarras);

    boolean existsByEmpresaIdAndCodigoBarrasAndAtivoTrueAndIdNot(Long empresaId, String codigoBarras, Long id);

    /** Produtos ativos da empresa cujo nome contém o termo ou cujo código é igual ao termo. Termo "" traz todos. */
    @Query(value = """
            select p from Produto p left join fetch p.fornecedorPrincipal
            where p.empresaId = :empresaId and p.ativo = true
              and (lower(p.nome) like lower(concat('%', :termo, '%')) or p.codigoBarras = :termo)
            """,
            countQuery = """
            select count(p) from Produto p
            where p.empresaId = :empresaId and p.ativo = true
              and (lower(p.nome) like lower(concat('%', :termo, '%')) or p.codigoBarras = :termo)
            """)
    Page<Produto> buscarAtivos(@Param("empresaId") Long empresaId, @Param("termo") String termo, Pageable pageable);
}
