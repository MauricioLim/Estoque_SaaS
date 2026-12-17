package com.saas.validade.compartilhado.seguranca;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@ConfigurationProperties("app.jwt")
public record JwtProperties(String segredo, Duration expiracao) {

    public JwtProperties {
        if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("app.jwt.segredo (JWT_SECRET) precisa ter ao menos 32 bytes");
        }
        if (expiracao == null) {
            expiracao = Duration.ofHours(8);
        }
    }
}
