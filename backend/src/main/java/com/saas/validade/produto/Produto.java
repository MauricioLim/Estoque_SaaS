package com.saas.validade.produto;

import com.saas.validade.fornecedor.Fornecedor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "produto")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false, updatable = false)
    private Long empresaId;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(name = "codigo_barras", length = 50)
    private String codigoBarras;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 5)
    private UnidadeMedida unidade;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fornecedor_principal_id")
    private Fornecedor fornecedorPrincipal;

    @Column(nullable = false)
    private boolean ativo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Produto() {
    }

    public Produto(Long empresaId, String nome, String codigoBarras, UnidadeMedida unidade,
                   Fornecedor fornecedorPrincipal) {
        this.empresaId = empresaId;
        this.ativo = true;
        this.criadoEm = OffsetDateTime.now();
        atualizar(nome, codigoBarras, unidade, fornecedorPrincipal);
    }

    public void atualizar(String nome, String codigoBarras, UnidadeMedida unidade, Fornecedor fornecedorPrincipal) {
        this.nome = nome;
        this.codigoBarras = codigoBarras;
        this.unidade = unidade;
        this.fornecedorPrincipal = fornecedorPrincipal;
    }

    public void inativar() {
        this.ativo = false;
    }

    public Long getId() {
        return id;
    }

    public Long getEmpresaId() {
        return empresaId;
    }

    public String getNome() {
        return nome;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public UnidadeMedida getUnidade() {
        return unidade;
    }

    public Fornecedor getFornecedorPrincipal() {
        return fornecedorPrincipal;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }
}
