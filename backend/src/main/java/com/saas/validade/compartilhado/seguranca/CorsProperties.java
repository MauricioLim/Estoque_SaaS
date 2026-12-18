package com.saas.validade.compartilhado.seguranca;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Origens de navegador aceitas pela API (RN34). Vem de CORS_ALLOWED_ORIGINS, lista separada por vírgula.
 * A API não sobe se a lista estiver vazia, tiver item em branco ou "*": nunca liberamos qualquer origem.
 */
@ConfigurationProperties("app.cors")
public record CorsProperties(List<String> origens) {

    public CorsProperties {
        if (origens == null || origens.isEmpty()) {
            throw new IllegalArgumentException(
                    "app.cors.origens (CORS_ALLOWED_ORIGINS) precisa ter ao menos uma origem");
        }
        origens = origens.stream().map(CorsProperties::validar).toList();
    }

    private static String validar(String origem) {
        if (origem == null || origem.isBlank()) {
            throw new IllegalArgumentException(
                    "app.cors.origens (CORS_ALLOWED_ORIGINS) não pode ter origem em branco");
        }
        String limpa = origem.strip();
        if (limpa.contains("*")) {
            throw new IllegalArgumentException(
                    "app.cors.origens (CORS_ALLOWED_ORIGINS) não pode liberar qualquer origem com \"*\"");
        }
        return limpa;
    }
}
