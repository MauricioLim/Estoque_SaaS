package com.saas.validade.fornecedor;

import com.saas.validade.compartilhado.erro.NaoEncontradoException;
import com.saas.validade.compartilhado.seguranca.TenantContext;
import com.saas.validade.fornecedor.dto.FornecedorRequest;
import com.saas.validade.fornecedor.dto.FornecedorResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FornecedorService {

    private final FornecedorRepository fornecedores;
    private final TenantContext tenant;

    public FornecedorService(FornecedorRepository fornecedores, TenantContext tenant) {
        this.fornecedores = fornecedores;
        this.tenant = tenant;
    }

    @Transactional
    public FornecedorResponse criar(FornecedorRequest req) {
        Fornecedor fornecedor = new Fornecedor(tenant.empresaId(), req.nome().trim(),
                textoOuNull(req.telefone()), req.prazoEntregaDias());
        return FornecedorResponse.de(fornecedores.save(fornecedor));
    }

    @Transactional(readOnly = true)
    public List<FornecedorResponse> listar(boolean incluirInativos) {
        Long empresaId = tenant.empresaId();
        List<Fornecedor> lista = incluirInativos
                ? fornecedores.findAllByEmpresaIdOrderByNome(empresaId)
                : fornecedores.findAllByEmpresaIdAndAtivoTrueOrderByNome(empresaId);
        return lista.stream().map(FornecedorResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public FornecedorResponse buscar(Long id) {
        return FornecedorResponse.de(buscarDaEmpresa(id));
    }

    @Transactional
    public FornecedorResponse atualizar(Long id, FornecedorRequest req) {
        Fornecedor fornecedor = buscarDaEmpresa(id);
        fornecedor.atualizar(req.nome().trim(), textoOuNull(req.telefone()), req.prazoEntregaDias());
        return FornecedorResponse.de(fornecedor);
    }

    /** Não apaga: lotes e relatórios de perda continuam referenciando o fornecedor. */
    @Transactional
    public void inativar(Long id) {
        buscarDaEmpresa(id).inativar();
    }

    private Fornecedor buscarDaEmpresa(Long id) {
        return fornecedores.findByIdAndEmpresaId(id, tenant.empresaId())
                .orElseThrow(() -> new NaoEncontradoException("Fornecedor não encontrado"));
    }

    private static String textoOuNull(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
