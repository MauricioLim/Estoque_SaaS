package com.saas.validade.produto.dto;

import com.saas.validade.fornecedor.Fornecedor;
import com.saas.validade.produto.Produto;
import com.saas.validade.produto.UnidadeMedida;

public record ProdutoResponse(Long id, String nome, String codigoBarras, UnidadeMedida unidade,
                              FornecedorResumo fornecedorPrincipal, boolean ativo) {

    public record FornecedorResumo(Long id, String nome) {
    }

    public static ProdutoResponse de(Produto p) {
        Fornecedor f = p.getFornecedorPrincipal();
        return new ProdutoResponse(p.getId(), p.getNome(), p.getCodigoBarras(), p.getUnidade(),
                f == null ? null : new FornecedorResumo(f.getId(), f.getNome()), p.isAtivo());
    }
}
