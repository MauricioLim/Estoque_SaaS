package com.saas.validade.usuario.dto;

import com.saas.validade.empresa.Empresa;
import com.saas.validade.usuario.Usuario;

/** Resposta do GET /api/me: o próprio usuário e a própria empresa, sem senha (RN11). */
public record MeResponse(UsuarioResponse usuario, EmpresaResumo empresa) {

    public record EmpresaResumo(Long id, String nome) {
    }

    /** Chame dentro da transação: a empresa do usuário é LAZY. */
    public static MeResponse de(Usuario usuario) {
        Empresa empresa = usuario.getEmpresa();
        return new MeResponse(UsuarioResponse.de(usuario), new EmpresaResumo(empresa.getId(), empresa.getNome()));
    }
}
