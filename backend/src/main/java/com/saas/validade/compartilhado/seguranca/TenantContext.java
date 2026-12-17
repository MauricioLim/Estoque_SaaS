package com.saas.validade.compartilhado.seguranca;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Única fonte do contexto da empresa: o token do usuário autenticado.
 * Nunca receba empresaId por path, query ou corpo da requisição.
 */
@Component
public class TenantContext {

    public static final String CLAIM_EMPRESA_ID = "empresa_id";
    public static final String CLAIM_PAPEL = "papel";

    public Long empresaId() {
        Object valor = jwt().getClaim(CLAIM_EMPRESA_ID);
        if (valor instanceof Number numero) {
            return numero.longValue();
        }
        throw new IllegalStateException("Token sem claim " + CLAIM_EMPRESA_ID);
    }

    public Long usuarioId() {
        return Long.valueOf(jwt().getSubject());
    }

    private Jwt jwt() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao instanceof JwtAuthenticationToken token) {
            return token.getToken();
        }
        throw new IllegalStateException("Nenhum usuário autenticado no contexto");
    }
}
