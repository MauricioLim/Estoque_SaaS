package com.saas.validade.compartilhado.validacao;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextoVisivelValidatorTest {

    private final TextoVisivelValidator validator = new TextoVisivelValidator();

    @Test
    void aceitaTextoNormalAcentosEmojiENulo() {
        assertThat(validator.isValid("Ana Paula", null)).isTrue();
        assertThat(validator.isValid("João\u00a0Conceição", null)).isTrue();
        assertThat(validator.isValid("Padaria \uD83E\uDD50", null)).isTrue();
        assertThat(validator.isValid(null, null)).isTrue();
    }

    @Test
    void recusaCaractereDeControle() {
        assertThat(validator.isValid("Ana\u0000Paula", null)).isFalse();
        assertThat(validator.isValid("Ana\nPaula", null)).isFalse();
    }

    @Test
    void recusaTextoSoComInvisiveis() {
        assertThat(validator.isValid("\u00a0\u00a0", null)).isFalse();
        assertThat(validator.isValid("\u200b", null)).isFalse();
        assertThat(validator.isValid("\ufeff \u2007", null)).isFalse();
        assertThat(validator.isValid("", null)).isFalse();
    }
}
