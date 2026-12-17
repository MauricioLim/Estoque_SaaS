package com.saas.validade.compartilhado.validacao;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

public class SenhaBcryptValidator implements ConstraintValidator<SenhaBcrypt, String> {

    /** Limite do algoritmo BCrypt. */
    public static final int MAX_BYTES = 72;

    @Override
    public boolean isValid(String senha, ConstraintValidatorContext context) {
        return senha == null || senha.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}
