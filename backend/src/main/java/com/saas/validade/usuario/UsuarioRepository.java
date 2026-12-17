package com.saas.validade.usuario;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /**
     * Busca global por e-mail. Use SOMENTE no login e no cadastro: é o único ponto em que
     * ainda não existe empresa no contexto. Qualquer outra consulta deve filtrar por empresa.
     */
    Optional<Usuario> findByEmail(String email);

    /**
     * Também global, de propósito: o e-mail é único no sistema todo porque o login é só por e-mail.
     * Usado no cadastro de empresa e na criação de funcionário (UsuarioService.criar).
     */
    boolean existsByEmail(String email);

    List<Usuario> findAllByEmpresaIdOrderByNome(Long empresaId);

    Optional<Usuario> findByIdAndEmpresaId(Long id, Long empresaId);
}
