package com.saas.validade.compartilhado.seguranca;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** RN34: a lista de origens nunca libera qualquer origem e nunca fica vazia. */
class CorsPropertiesTest {

    @Test
    void duasOrigensComEspacosViramDuasOrigensLimpas() {
        CorsProperties props = new CorsProperties(List.of(" http://localhost:5173 ", "  http://192.168.0.10:5173"));

        assertThat(props.origens()).containsExactly("http://localhost:5173", "http://192.168.0.10:5173");
    }

    @Test
    void recusaAsterisco() {
        assertThatThrownBy(() -> new CorsProperties(List.of("http://localhost:5173", " * ")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("qualquer origem");
    }

    @Test
    void recusaAsteriscoDentroDaOrigem() {
        assertThatThrownBy(() -> new CorsProperties(List.of("https://*.exemplo.com")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("qualquer origem");
    }

    @Test
    void recusaListaVazia() {
        assertThatThrownBy(() -> new CorsProperties(List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ao menos uma origem");
    }

    @Test
    void recusaListaNula() {
        assertThatThrownBy(() -> new CorsProperties(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ao menos uma origem");
    }

    @Test
    void recusaItemEmBranco() {
        assertThatThrownBy(() -> new CorsProperties(List.of("http://localhost:5173", "   ")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("em branco");
        assertThatThrownBy(() -> new CorsProperties(Arrays.asList("http://localhost:5173", null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("em branco");
    }
}
