package com.saas.validade.produto.dto;

import com.saas.validade.produto.UnidadeMedida;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProdutoRequest(
        @NotBlank @Size(max = 150) String nome,
        @Size(max = 50) String codigoBarras,
        @NotNull UnidadeMedida unidade,
        Long fornecedorPrincipalId) {
}
