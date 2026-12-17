package com.saas.validade.usuario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Criação de funcionário pelo DONO. Não tem campo papel: todo usuário criado aqui é FUNCIONARIO,
 * e um "papel" enviado no corpo é ignorado. A empresa vem do token, nunca do corpo.
 */
public record NovoUsuarioRequest(
        @NotBlank @Size(max = 150) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        // BCrypt considera no máximo 72 bytes.
        @NotBlank @Size(min = 8, max = 72) String senha) {

    public NovoUsuarioRequest {
        // trim aqui para o @Email validar o valor já sem espaços (RN2)
        email = email == null ? null : email.trim();
    }
}
