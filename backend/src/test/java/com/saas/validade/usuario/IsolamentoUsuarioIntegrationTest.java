package com.saas.validade.usuario;

import com.jayway.jsonpath.JsonPath;
import com.saas.validade.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static com.saas.validade.ApiTestSupport.SENHA_PADRAO;
import static com.saas.validade.ApiTestSupport.cadastrarEmpresa;
import static com.saas.validade.ApiTestSupport.criarFuncionario;
import static com.saas.validade.ApiTestSupport.emailUnico;
import static com.saas.validade.ApiTestSupport.login;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    @Test
    void ca22DonoDeBNaoBuscaNemAlteraFuncionarioAtivoDeA() throws Exception {
        String tokenA = cadastrarEmpresa(mvc, "Empresa A");
        String tokenB = cadastrarEmpresa(mvc, "Empresa B");
        String email = emailUnico();
        Long idFuncionarioA = criarFuncionario(mvc, tokenA, "Bruno", email, SENHA_PADRAO);

        mvc.perform(get("/api/usuarios/{id}", idFuncionarioA).header("Authorization", tokenB))
                .andExpect(status().isNotFound());
        desativar(tokenB, idFuncionarioA).andExpect(status().isNotFound());
        reativar(tokenB, idFuncionarioA).andExpect(status().isNotFound());

        mvc.perform(get("/api/usuarios/{id}", idFuncionarioA).header("Authorization", tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));
        // login() exige 200: o funcionário de A continua entrando.
        login(mvc, email, SENHA_PADRAO);
    }

    @Test
    void ca22DonoDeBNaoReativaFuncionarioInativoDeA() throws Exception {
        String tokenA = cadastrarEmpresa(mvc, "Empresa A");
        String tokenB = cadastrarEmpresa(mvc, "Empresa B");
        String email = emailUnico();
        Long idFuncionarioA = criarFuncionario(mvc, tokenA, "Bruno", email, SENHA_PADRAO);
        desativar(tokenA, idFuncionarioA).andExpect(status().isOk());

        reativar(tokenB, idFuncionarioA).andExpect(status().isNotFound());

        mvc.perform(get("/api/usuarios/{id}", idFuncionarioA).header("Authorization", tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "senha": "%s"}
                                """.formatted(email, SENHA_PADRAO)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ca23FuncionarioCriadoPorANaoApareceNaListaDeB() throws Exception {
        String tokenA = cadastrarEmpresa(mvc, "Empresa A");
        String tokenB = cadastrarEmpresa(mvc, "Empresa B");
        criarFuncionario(mvc, tokenA, "Bruno", emailUnico(), SENHA_PADRAO);

        mvc.perform(get("/api/usuarios").header("Authorization", tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Dono Empresa B"))
                .andExpect(jsonPath("$[0].papel").value("DONO"));
    }

    private ResultActions desativar(String token, Long id) throws Exception {
        return mvc.perform(post("/api/usuarios/{id}/desativar", id).header("Authorization", token));
    }

    private ResultActions reativar(String token, Long id) throws Exception {
        return mvc.perform(post("/api/usuarios/{id}/reativar", id).header("Authorization", token));
    }
}
