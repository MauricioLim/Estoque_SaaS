package com.saas.validade.usuario;

import com.jayway.jsonpath.JsonPath;
import com.saas.validade.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static com.saas.validade.ApiTestSupport.cadastrarEmpresa;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Empresa B nunca enxerga dados da empresa A. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class IsolamentoUsuarioIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void empresaSoListaSeusProprios() throws Exception {
        String tokenA = cadastrarEmpresa(mvc, "Empresa A");
        String tokenB = cadastrarEmpresa(mvc, "Empresa B");

        mvc.perform(get("/api/usuarios").header("Authorization", tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Dono Empresa A"));

        mvc.perform(get("/api/usuarios").header("Authorization", tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Dono Empresa B"));
    }

    @Test
    void buscarUsuarioDeOutraEmpresaRetorna404() throws Exception {
        String tokenA = cadastrarEmpresa(mvc, "Empresa A");
        String tokenB = cadastrarEmpresa(mvc, "Empresa B");

        String listaA = mvc.perform(get("/api/usuarios").header("Authorization", tokenA))
                .andReturn().getResponse().getContentAsString();
        Integer idDonoA = JsonPath.read(listaA, "$[0].id");

        mvc.perform(get("/api/usuarios/{id}", idDonoA).header("Authorization", tokenA))
                .andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/{id}", idDonoA).header("Authorization", tokenB))
                .andExpect(status().isNotFound());
    }
}
