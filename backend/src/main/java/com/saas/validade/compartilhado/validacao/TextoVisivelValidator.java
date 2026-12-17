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
        boolean temVisivel = false;
        // codePoints para tratar certo emojis e outros caracteres fora do BMP.
        for (int c : texto.codePoints().toArray()) {
            if (Character.getType(c) == Character.CONTROL) {
                return false; // U+0000, tab, quebra de linha etc.
            }
            if (!Texto.invisivel(c)) {
                temVisivel = true;
            }
        }
        return temVisivel;
    }
}
