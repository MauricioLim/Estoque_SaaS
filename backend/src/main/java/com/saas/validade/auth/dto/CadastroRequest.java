package com.saas.validade.auth.dto;

import com.saas.validade.compartilhado.Texto;
import com.saas.validade.compartilhado.validacao.SenhaBcrypt;
import com.saas.validade.compartilhado.validacao.TextoVisivel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CadastroRequest(
        @NotBlank @TextoVisivel @Size(max = 150) String nomeEmpresa,
        @NotBlank @TextoVisivel @Size(max = 150) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        // @Size conta caracteres; @SenhaBcrypt garante o limite de 72 bytes do BCrypt.
        @NotBlank @Size(min = 8, max = 72) @SenhaBcrypt String senha) {

    public CadastroRequest {
        // remove espaços das pontas, inclusive U+00A0 (que trim e strip não removem), antes do @Email (RN2)
        email = Texto.aparar(email);
    }
}
