package com.saas.validade.fornecedor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "fornecedor")
public class Fornecedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false, updatable = false)
    private Long empresaId;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(length = 20)
    private String telefone;

    @Column(name = "prazo_entrega_dias")
    private Integer prazoEntregaDias;

    @Column(nullable = false)
    private boolean ativo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Fornecedor() {
    }

    public Fornecedor(Long empresaId, String nome, String telefone, Integer prazoEntregaDias) {
        this.empresaId = empresaId;
        this.ativo = true;
        this.criadoEm = OffsetDateTime.now();
        atualizar(nome, telefone, prazoEntregaDias);
    }

    public void atualizar(String nome, String telefone, Integer prazoEntregaDias) {
        this.nome = nome;
        this.telefone = telefone;
        this.prazoEntregaDias = prazoEntregaDias;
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

    public String getTelefone() {
        return telefone;
    }

    public Integer getPrazoEntregaDias() {
        return prazoEntregaDias;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public OffsetDateTime getCriadoEm() {
        return criadoEm;
    }
}
