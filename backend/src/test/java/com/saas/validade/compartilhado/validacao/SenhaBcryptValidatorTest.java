package com.saas.validade.compartilhado.validacao;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SenhaBcryptValidatorTest {

    private final SenhaBcryptValidator validator = new SenhaBcryptValidator();

    @Test
    void contaBytesUtf8EnaoCaracteres() {
        assertThat(validator.isValid("\u00e7".repeat(36), null)).isTrue();  // 72 bytes
        assertThat(validator.isValid("\u00e7".repeat(37), null)).isFalse(); // 74 bytes, 37 caracteres
        assertThat(validator.isValid("a".repeat(72), null)).isTrue();
        assertThat(validator.isValid("a".repeat(73), null)).isFalse();
    }

    @Test
    void nuloEhValido() {
        assertThat(validator.isValid(null, null)).isTrue();
    }
}
