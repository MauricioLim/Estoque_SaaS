package com.saas.validade.usuario;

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
import static com.saas.validade.ApiTestSupport.novoUsuarioJson;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Bugs encontrados no QA de 2026-12-17 (gestão de usuários). Os três testes FALHAM hoje
 * e devem passar quando o dev-backend corrigir B1, B2 e B3.
 * Os caracteres especiais vão como escape JSON (\\uXXXX) para não depender do encoding do fonte.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BordasCriacaoUsuarioIntegrationTest {

    /** Escape JSON de espaço não quebrável (U+00A0), comum em texto copiado de planilha, site ou WhatsApp. */
    private static final String NBSP = "\\" + "u00a0";
    private static final String ZERO_WIDTH = "\\" + "u200b";
    private static final String NULO = "\\" + "u0000";

    @Autowired
    MockMvc mvc;

    /** B1 (RN2): e-mail com espaço não quebrável na ponta cria um segundo usuário com o "mesmo" e-mail. */
    @Test
    void b1EmailComEspacoNaoQuebravelNaPontaContaComoJaCadastrado() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa QA B1");
        String email = emailUnico();
        criarFuncionario(mvc, tokenDono, "Bruno", email, SENHA_PADRAO);

        mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson("Bruno Copia", email + NBSP, SENHA_PADRAO)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("E-mail já cadastrado"));

        mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    /** B2: nome com caractere nulo responde 409 "Conflito com dados existentes" (erro do Postgres), e não 400. */
    @Test
    void b2NomeComCaractereNuloDa400() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa QA B2");

        mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson("Ana" + NULO + "Paula", emailUnico(), SENHA_PADRAO)))
                .andExpect(status().isBadRequest());
    }

    /** B3 (RN3, nome obrigatório): nome só com caracteres invisíveis é aceito e aparece em branco na lista. */
    @Test
    void b3NomeSoComCaracteresInvisiveisDa400() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa QA B3");

        mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson(NBSP + NBSP, emailUnico(), SENHA_PADRAO)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson(ZERO_WIDTH, emailUnico(), SENHA_PADRAO)))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(jsonPath("$", hasSize(1)));
    }
}
