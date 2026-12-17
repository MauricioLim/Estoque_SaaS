package com.saas.validade.usuario.dto;

import com.saas.validade.compartilhado.Texto;
import com.saas.validade.compartilhado.validacao.SenhaBcrypt;
import com.saas.validade.compartilhado.validacao.TextoVisivel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Criação de funcionário pelo DONO. Não tem campo papel: todo usuário criado aqui é FUNCIONARIO,
 * e um "papel" enviado no corpo é ignorado. A empresa vem do token, nunca do corpo.
 */
public record NovoUsuarioRequest(
        @NotBlank @TextoVisivel @Size(max = 150) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        // @Size conta caracteres; @SenhaBcrypt garante o limite de 72 bytes do BCrypt.
        @NotBlank @Size(min = 8, max = 72) @SenhaBcrypt String senha) {

    public NovoUsuarioRequest {
        // remove espaços das pontas, inclusive U+00A0 (que trim e strip não removem), antes do @Email (RN2)
        email = Texto.aparar(email);
    }
}
