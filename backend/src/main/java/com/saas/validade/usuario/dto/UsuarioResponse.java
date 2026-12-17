package com.saas.validade.usuario.dto;

import com.saas.validade.usuario.Papel;
import com.saas.validade.usuario.Usuario;

public record UsuarioResponse(Long id, String nome, String email, Papel papel, boolean ativo) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNome(), usuario.getEmail(),
                usuario.getPapel(), usuario.isAtivo());
    }
}
