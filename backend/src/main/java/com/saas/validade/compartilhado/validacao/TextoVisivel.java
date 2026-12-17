package com.saas.validade.compartilhado.validacao;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Texto que uma pessoa consegue ler: sem caractere de controle (ex.: U+0000, que o Postgres recusa)
 * e com pelo menos um caractere visível (não aceita nome feito só de U+00A0 ou U+200B).
 * null é válido: use junto com @NotBlank.
 */
@Documented
@Constraint(validatedBy = TextoVisivelValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface TextoVisivel {

    String message() default "deve ter texto visível e não pode ter caracteres de controle";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
