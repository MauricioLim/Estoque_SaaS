package com.saas.validade.fornecedor.dto;

import com.saas.validade.fornecedor.Fornecedor;

public record FornecedorResponse(Long id, String nome, String telefone, Integer prazoEntregaDias, boolean ativo) {

    public static FornecedorResponse de(Fornecedor f) {
        return new FornecedorResponse(f.getId(), f.getNome(), f.getTelefone(), f.getPrazoEntregaDias(), f.isAtivo());
    }
}
