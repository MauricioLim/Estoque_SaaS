package com.saas.validade.produto;

import com.saas.validade.compartilhado.erro.ConflitoException;
import com.saas.validade.compartilhado.erro.RequisicaoInvalidaException;
import com.saas.validade.compartilhado.seguranca.TenantContext;
import com.saas.validade.fornecedor.Fornecedor;
import com.saas.validade.fornecedor.FornecedorRepository;
import com.saas.validade.produto.dto.ProdutoRequest;
import com.saas.validade.produto.dto.ProdutoResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProdutoServiceTest {

    private static final Long EMPRESA = 10L;

    @Mock ProdutoRepository produtos;
    @Mock FornecedorRepository fornecedores;
    @Mock TenantContext tenant;
    @InjectMocks ProdutoService service;

    @BeforeEach
    void setUp() {
        when(tenant.empresaId()).thenReturn(EMPRESA);
        when(produtos.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void codigoDeBarrasEmBrancoViraNuloENaoConsultaDuplicidade() {
        ProdutoResponse r = service.criar(new ProdutoRequest(" Pão francês ", "   ", UnidadeMedida.KG, null));

        assertThat(r.codigoBarras()).isNull();
        assertThat(r.nome()).isEqualTo("Pão francês");
        verify(produtos, never()).existsByEmpresaIdAndCodigoBarrasAndAtivoTrue(any(), anyString());
    }

    @Test
    void codigoDuplicadoNaEmpresaLancaConflito() {
        when(produtos.existsByEmpresaIdAndCodigoBarrasAndAtivoTrue(EMPRESA, "789")).thenReturn(true);

        assertThatThrownBy(() -> service.criar(new ProdutoRequest("Leite", " 789 ", UnidadeMedida.UN, null)))
                .isInstanceOf(ConflitoException.class);
        verify(produtos, never()).save(any());
    }

    @Test
    void fornecedorDeOutraEmpresaOuInexistenteEhRejeitado() {
        when(fornecedores.findByIdAndEmpresaId(99L, EMPRESA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.criar(new ProdutoRequest("Leite", null, UnidadeMedida.UN, 99L)))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    void fornecedorInativoEhRejeitado() {
        Fornecedor inativo = new Fornecedor(EMPRESA, "Laticínios", null, 3);
        inativo.inativar();
        when(fornecedores.findByIdAndEmpresaId(5L, EMPRESA)).thenReturn(Optional.of(inativo));

        assertThatThrownBy(() -> service.criar(new ProdutoRequest("Leite", null, UnidadeMedida.UN, 5L)))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    void atualizarMantendoOProprioCodigoNaoEhConflito() {
        Produto existente = new Produto(EMPRESA, "Leite", "789", UnidadeMedida.UN, null);
        when(produtos.findByIdAndEmpresaId(1L, EMPRESA)).thenReturn(Optional.of(existente));
        when(produtos.existsByEmpresaIdAndCodigoBarrasAndAtivoTrueAndIdNot(EMPRESA, "789", 1L)).thenReturn(false);

        ProdutoResponse r = service.atualizar(1L, new ProdutoRequest("Leite integral", "789", UnidadeMedida.UN, null));

        assertThat(r.nome()).isEqualTo("Leite integral");
    }

    @Test
    void tamanhoDePaginaEhLimitado() {
        when(produtos.buscarAtivos(any(), any(), any())).thenReturn(org.springframework.data.domain.Page.empty());

        service.listar(null, -1, 10_000);

        verify(produtos).buscarAtivos(org.mockito.ArgumentMatchers.eq(EMPRESA), org.mockito.ArgumentMatchers.eq(""),
                org.mockito.ArgumentMatchers.argThat(p -> p.getPageSize() == ProdutoService.TAMANHO_MAXIMO_PAGINA
                        && p.getPageNumber() == 0));
    }
}
