package com.saas.validade.compartilhado.validacao;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * O BCrypt só aceita até 72 BYTES em UTF-8. @Size conta caracteres: 37 "ç" são 37 caracteres
 * mas 74 bytes, e o encoder lança exceção (500). null é válido: use junto com @NotBlank.
 */
@Documented
@Constraint(validatedBy = SenhaBcryptValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface SenhaBcrypt {

    String message() default "senha muito longa: use no máximo 72 bytes (letras acentuadas contam como 2)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
