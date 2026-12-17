package com.saas.validade.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CadastroRequest(
        @NotBlank @Size(max = 150) String nomeEmpresa,
        @NotBlank @Size(max = 150) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        // BCrypt considera no máximo 72 bytes.
        @NotBlank @Size(min = 8, max = 72) String senha) {

    public CadastroRequest {
        // trim aqui para o @Email validar o valor já sem espaços (RN2)
        email = email == null ? null : email.trim();
    }
}
