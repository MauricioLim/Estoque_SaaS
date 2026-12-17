package com.saas.validade.fornecedor;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FornecedorRepository extends JpaRepository<Fornecedor, Long> {

    Optional<Fornecedor> findByIdAndEmpresaId(Long id, Long empresaId);

    List<Fornecedor> findAllByEmpresaIdOrderByNome(Long empresaId);

    List<Fornecedor> findAllByEmpresaIdAndAtivoTrueOrderByNome(Long empresaId);
}
