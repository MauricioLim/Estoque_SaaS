package com.saas.validade.fornecedor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record FornecedorRequest(
        @NotBlank @Size(max = 150) String nome,
        @Size(max = 20) String telefone,
        @PositiveOrZero @Max(365) Integer prazoEntregaDias) {
}
