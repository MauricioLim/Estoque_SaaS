package com.saas.validade.auth;

import com.saas.validade.auth.dto.TokenResponse;
import com.saas.validade.compartilhado.seguranca.JwtProperties;
import com.saas.validade.compartilhado.seguranca.TenantContext;
import com.saas.validade.usuario.Usuario;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final Duration expiracao;

    public TokenService(JwtEncoder encoder, JwtProperties props) {
        this.encoder = encoder;
        this.expiracao = props.expiracao();
    }

    public TokenResponse gerar(Usuario usuario) {
        Instant agora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("validade")
                .issuedAt(agora)
                .expiresAt(agora.plus(expiracao))
                .subject(usuario.getId().toString())
                .claim(TenantContext.CLAIM_EMPRESA_ID, usuario.getEmpresa().getId())
                .claim(TenantContext.CLAIM_PAPEL, usuario.getPapel().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", expiracao.toSeconds());
    }
}
