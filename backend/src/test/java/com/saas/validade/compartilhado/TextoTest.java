package com.saas.validade.compartilhado;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextoTest {

    @Test
    void apararRemoveEspacoNaoQuebravelEZeroWidthDasPontas() {
        assertThat(Texto.aparar("\u00a0 ana@x.com\u200b\u00a0")).isEqualTo("ana@x.com");
        assertThat(Texto.aparar("\ufeffAna Paula\u202f")).isEqualTo("Ana Paula");
    }

    @Test
    void apararMantemOMeioENulo() {
        assertThat(Texto.aparar(" Ana\u00a0Paula ")).isEqualTo("Ana\u00a0Paula");
        assertThat(Texto.aparar("\u00a0\u200b")).isEmpty();
        assertThat(Texto.aparar(null)).isNull();
    }

    @Test
    void temControleDetectaNuloETabEIgnoraNulo() {
        assertThat(Texto.temControle("ana\u0000@x.com")).isTrue();
        assertThat(Texto.temControle("\tana")).isTrue();
        assertThat(Texto.temControle("Ana\u00a0Paula\u200b")).isFalse();
        assertThat(Texto.temControle(null)).isFalse();
    }

    /** Documenta o motivo do utilitário: o Java não considera U+00A0 espaço em trim nem em strip. */
    @Test
    void trimEStripDoJavaNaoRemovemEspacoNaoQuebravel() {
        assertThat("a\u00a0".trim()).isEqualTo("a\u00a0");
        assertThat("a\u00a0".strip()).isEqualTo("a\u00a0");
    }
}
