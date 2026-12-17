package com.saas.validade.compartilhado.validacao;

import com.saas.validade.compartilhado.Texto;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TextoVisivelValidator implements ConstraintValidator<TextoVisivel, String> {

    @Override
    public boolean isValid(String texto, ConstraintValidatorContext context) {
        if (texto == null) {
            return true;
        }
        // Sem controle (U+0000 etc.) e com pelo menos um caractere visível (codePoints trata emojis).
        return !Texto.temControle(texto) && texto.codePoints().anyMatch(c -> !Texto.invisivel(c));
    }
}
