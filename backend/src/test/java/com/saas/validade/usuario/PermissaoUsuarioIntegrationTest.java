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

import static com.saas.validade.ApiTestSupport.SENHA_PADRAO;
import static com.saas.validade.ApiTestSupport.cadastrarEmpresa;
import static com.saas.validade.ApiTestSupport.criarFuncionario;
import static com.saas.validade.ApiTestSupport.emailUnico;
import static com.saas.validade.ApiTestSupport.login;
import static com.saas.validade.ApiTestSupport.novoUsuarioJson;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Gestão de usuários é só do DONO: FUNCIONARIO recebe 403 e sem token dá 401. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PermissaoUsuarioIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void ca9FuncionarioNaoListaNemBuscaUsuarios() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA9");
        Long idDono = idDoDono(tokenDono);
        String emailFuncionario = emailUnico();
        Long idFuncionario = criarFuncionario(mvc, tokenDono, "Bruno", emailFuncionario, SENHA_PADRAO);
        String tokenFuncionario = login(mvc, emailFuncionario, SENHA_PADRAO);

        mvc.perform(get("/api/usuarios").header("Authorization", tokenFuncionario))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios/{id}", idFuncionario).header("Authorization", tokenFuncionario))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios/{id}", idDono).header("Authorization", tokenFuncionario))
                .andExpect(status().isForbidden());
    }

    @Test
    void funcionarioNaoCriaUsuarioEListaDoDonoNaoMuda() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa Criacao");
        String emailFuncionario = emailUnico();
        criarFuncionario(mvc, tokenDono, "Bruno", emailFuncionario, SENHA_PADRAO);
        String tokenFuncionario = login(mvc, emailFuncionario, SENHA_PADRAO);

        mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mvc.perform(post("/api/usuarios").header("Authorization", tokenFuncionario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson("Carla", emailUnico(), SENHA_PADRAO)))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void ca25SemTokenRetorna401() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA25");
        Long idDono = idDoDono(tokenDono);

        mvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios/{id}", idDono))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson("Carla", emailUnico(), SENHA_PADRAO)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void funcionarioPedindoUsuarioDeOutraEmpresaRecebe403EnaoNotFound() throws Exception {
        String tokenDonoA = cadastrarEmpresa(mvc, "Empresa A");
        String tokenDonoB = cadastrarEmpresa(mvc, "Empresa B");
        Long idDonoB = idDoDono(tokenDonoB);
        String emailFuncionarioA = emailUnico();
        criarFuncionario(mvc, tokenDonoA, "Bruno", emailFuncionarioA, SENHA_PADRAO);
        String tokenFuncionarioA = login(mvc, emailFuncionarioA, SENHA_PADRAO);

        mvc.perform(get("/api/usuarios/{id}", idDonoB).header("Authorization", tokenFuncionarioA))
                .andExpect(status().isForbidden());
    }

    /** Logo após o cadastro, a lista da empresa tem só o DONO. */
    private Long idDoDono(String tokenDono) throws Exception {
        String lista = mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(lista, "$[0].id")).longValue();
    }
}
