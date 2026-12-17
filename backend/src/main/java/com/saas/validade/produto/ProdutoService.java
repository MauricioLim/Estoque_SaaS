package com.saas.validade.produto;

import com.saas.validade.compartilhado.PaginaResponse;
import com.saas.validade.compartilhado.erro.ConflitoException;
import com.saas.validade.compartilhado.erro.NaoEncontradoException;
import com.saas.validade.compartilhado.erro.RequisicaoInvalidaException;
import com.saas.validade.compartilhado.seguranca.TenantContext;
import com.saas.validade.fornecedor.Fornecedor;
import com.saas.validade.fornecedor.FornecedorRepository;
import com.saas.validade.produto.dto.ProdutoRequest;
import com.saas.validade.produto.dto.ProdutoResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProdutoService {

    static final int TAMANHO_MAXIMO_PAGINA = 100;

    private final ProdutoRepository produtos;
    private final FornecedorRepository fornecedores;
    private final TenantContext tenant;

    public ProdutoService(ProdutoRepository produtos, FornecedorRepository fornecedores, TenantContext tenant) {
        this.produtos = produtos;
        this.fornecedores = fornecedores;
        this.tenant = tenant;
    }

    @Transactional
    public ProdutoResponse criar(ProdutoRequest req) {
        Long empresaId = tenant.empresaId();
        String codigo = normalizarCodigo(req.codigoBarras());
        if (codigo != null && produtos.existsByEmpresaIdAndCodigoBarrasAndAtivoTrue(empresaId, codigo)) {
            throw new ConflitoException("Já existe produto ativo com este código de barras");
        }
        Produto produto = new Produto(empresaId, req.nome().trim(), codigo, req.unidade(),
                resolverFornecedor(empresaId, req.fornecedorPrincipalId()));
        return ProdutoResponse.de(produtos.save(produto));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<ProdutoResponse> listar(String busca, int pagina, int tamanho) {
        String termo = busca == null ? "" : busca.trim();
        PageRequest pageRequest = PageRequest.of(Math.max(pagina, 0),
                Math.clamp(tamanho, 1, TAMANHO_MAXIMO_PAGINA), Sort.by("nome"));
        return PaginaResponse.de(produtos.buscarAtivos(tenant.empresaId(), termo, pageRequest), ProdutoResponse::de);
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscar(Long id) {
        return ProdutoResponse.de(buscarDaEmpresa(id));
    }

    /** Usado pela leitura de código de barras na câmera. */
    @Transactional(readOnly = true)
    public ProdutoResponse buscarPorCodigoBarras(String codigoBarras) {
        String codigo = normalizarCodigo(codigoBarras);
        return produtos.findByEmpresaIdAndCodigoBarrasAndAtivoTrue(tenant.empresaId(), codigo)
                .map(ProdutoResponse::de)
                .orElseThrow(() -> new NaoEncontradoException("Produto não encontrado"));
    }

    @Transactional
    public ProdutoResponse atualizar(Long id, ProdutoRequest req) {
        Long empresaId = tenant.empresaId();
        Produto produto = buscarDaEmpresa(id);
        String codigo = normalizarCodigo(req.codigoBarras());
        if (codigo != null && produto.isAtivo()
                && produtos.existsByEmpresaIdAndCodigoBarrasAndAtivoTrueAndIdNot(empresaId, codigo, id)) {
            throw new ConflitoException("Já existe produto ativo com este código de barras");
        }
        produto.atualizar(req.nome().trim(), codigo, req.unidade(),
                resolverFornecedor(empresaId, req.fornecedorPrincipalId()));
        return ProdutoResponse.de(produto);
    }

    /** Não apaga: lotes e movimentações continuam referenciando o produto. Libera o código de barras. */
    @Transactional
    public void inativar(Long id) {
        buscarDaEmpresa(id).inativar();
    }

    private Produto buscarDaEmpresa(Long id) {
        return produtos.findByIdAndEmpresaId(id, tenant.empresaId())
                .orElseThrow(() -> new NaoEncontradoException("Produto não encontrado"));
    }

    private Fornecedor resolverFornecedor(Long empresaId, Long fornecedorId) {
        if (fornecedorId == null) {
            return null;
        }
        // Mesma mensagem para "não existe" e "é de outra empresa": não revela dados de outros clientes.
        return fornecedores.findByIdAndEmpresaId(fornecedorId, empresaId)
                .filter(Fornecedor::isAtivo)
                .orElseThrow(() -> new RequisicaoInvalidaException("Fornecedor não encontrado ou inativo"));
    }

    static String normalizarCodigo(String codigo) {
        return codigo == null || codigo.isBlank() ? null : codigo.trim();
    }
}
