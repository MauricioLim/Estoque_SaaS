package com.saas.validade.produto;

import com.jayway.jsonpath.JsonPath;
import com.saas.validade.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static com.saas.validade.ApiTestSupport.cadastrarEmpresa;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Empresa B não lê, altera, inativa nem referencia produtos e fornecedores da empresa A. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class IsolamentoProdutoFornecedorIntegrationTest {

    private static final String CODIGO = "7894900011517";

    @Autowired
    MockMvc mvc;

    private String tokenA;
    private String tokenB;
    private Integer fornecedorA;
    private Integer produtoA;

    @BeforeEach
    void setUp() throws Exception {
        tokenA = cadastrarEmpresa(mvc, "Empresa A");
        tokenB = cadastrarEmpresa(mvc, "Empresa B");

        fornecedorA = JsonPath.read(mvc.perform(post("/api/fornecedores").header("Authorization", tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Fornecedor A", "prazoEntregaDias": 2}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");

        produtoA = JsonPath.read(mvc.perform(post("/api/produtos").header("Authorization", tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Refrigerante A", "codigoBarras": "%s", "unidade": "UN"}
                                """.formatted(CODIGO)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    @Test
    void empresaBNaoEnxergaProdutosDaA() throws Exception {
        mvc.perform(get("/api/produtos").header("Authorization", tokenB))
                .andExpect(jsonPath("$.totalElementos").value(0));
        mvc.perform(get("/api/produtos/{id}", produtoA).header("Authorization", tokenB))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/produtos/codigo-barras/" + CODIGO).header("Authorization", tokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void empresaBNaoAlteraNemInativaProdutoDaA() throws Exception {
        mvc.perform(put("/api/produtos/{id}", produtoA).header("Authorization", tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Hackeado", "unidade": "UN"}
                                """))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/produtos/{id}", produtoA).header("Authorization", tokenB))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/produtos/{id}", produtoA).header("Authorization", tokenA))
                .andExpect(jsonPath("$.nome").value("Refrigerante A"))
                .andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    void empresaBNaoEnxergaNemUsaFornecedorDaA() throws Exception {
        mvc.perform(get("/api/fornecedores").header("Authorization", tokenB))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/fornecedores/{id}", fornecedorA).header("Authorization", tokenB))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/fornecedores/{id}", fornecedorA).header("Authorization", tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Hackeado"}
                                """))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/fornecedores/{id}", fornecedorA).header("Authorization", tokenB))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/produtos").header("Authorization", tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Produto B", "unidade": "UN", "fornecedorPrincipalId": %d}
                                """.formatted(fornecedorA)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void mesmoCodigoDeBarrasEmEmpresasDiferentesEhPermitido() throws Exception {
        mvc.perform(post("/api/produtos").header("Authorization", tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Refrigerante B", "codigoBarras": "%s", "unidade": "UN"}
                                """.formatted(CODIGO)))
                .andExpect(status().isCreated());
    }
}
