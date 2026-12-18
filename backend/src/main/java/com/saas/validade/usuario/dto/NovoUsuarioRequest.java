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
        @NotBlank(message = "Informe o nome")
        @TextoVisivel(message = "O nome tem caracteres inválidos")
        @Size(max = 150, message = "O nome deve ter até 150 caracteres")
        String nome,

        @NotBlank(message = "Informe o e-mail")
        @Email(message = "E-mail inválido")
        @Size(max = 254, message = "O e-mail deve ter até 254 caracteres")
        String email,

        // @Size conta caracteres; @SenhaBcrypt garante o limite de 72 bytes do BCrypt.
        @NotBlank(message = "Informe a senha")
        @Size(min = 8, max = 72, message = "A senha deve ter de 8 a 72 caracteres")
        @SenhaBcrypt(message = "A senha deve ter no máximo 72 bytes (letras acentuadas contam como 2)")
        String senha) {

    public NovoUsuarioRequest {
        // remove espaços das pontas, inclusive U+00A0 (que trim e strip não removem), antes do @Email (RN2)
        email = Texto.aparar(email);
    }
}
