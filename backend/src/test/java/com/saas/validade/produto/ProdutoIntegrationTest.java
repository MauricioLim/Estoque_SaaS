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

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProdutoIntegrationTest {

    @Autowired
    MockMvc mvc;

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        token = cadastrarEmpresa(mvc, "Mercadinho");
    }

    @Test
    void fluxoCompletoComFornecedor() throws Exception {
        String fornecedor = mvc.perform(post("/api/fornecedores").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Laticínios Vale", "telefone": "47 99999-0000", "prazoEntregaDias": 3}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer fornecedorId = JsonPath.read(fornecedor, "$.id");

        String produto = mvc.perform(post("/api/produtos").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Leite integral 1L", "codigoBarras": "7891000100103",
                                 "unidade": "UN", "fornecedorPrincipalId": %d}
                                """.formatted(fornecedorId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fornecedorPrincipal.nome").value("Laticínios Vale"))
                .andReturn().getResponse().getContentAsString();
        Integer produtoId = JsonPath.read(produto, "$.id");

        mvc.perform(get("/api/produtos/codigo-barras/7891000100103").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(produtoId));

        mvc.perform(get("/api/produtos").param("busca", "LEITE").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].nome").value("Leite integral 1L"));

        mvc.perform(put("/api/produtos/{id}", produtoId).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Leite integral 1 litro", "codigoBarras": "7891000100103", "unidade": "UN"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Leite integral 1 litro"))
                .andExpect(jsonPath("$.fornecedorPrincipal").isEmpty());

        mvc.perform(delete("/api/produtos/{id}", produtoId).header("Authorization", token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/produtos").header("Authorization", token))
                .andExpect(jsonPath("$.totalElementos").value(0));
    }

    @Test
    void codigoDuplicadoRetorna409EInativarLiberaOCodigo() throws Exception {
        String corpo = """
                {"nome": "Arroz 5kg", "codigoBarras": "7890000000001", "unidade": "UN"}
                """;
        String criado = mvc.perform(post("/api/produtos").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        mvc.perform(post("/api/produtos").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isConflict());

        mvc.perform(delete("/api/produtos/{id}", (Integer) JsonPath.read(criado, "$.id"))
                        .header("Authorization", token))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/produtos").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated());
    }

    @Test
    void produtoSemCodigoEUnidadeInvalida() throws Exception {
        mvc.perform(post("/api/produtos").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Pão francês", "unidade": "KG"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoBarras").isEmpty());

        mvc.perform(post("/api/produtos").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Pão francês", "unidade": "TONELADA"}
                                """))
                .andExpect(status().isBadRequest());
    }
}
