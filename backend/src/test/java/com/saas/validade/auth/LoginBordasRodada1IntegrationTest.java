package com.saas.validade.auth;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * QA da rodada de correção 1 (gestão de usuários). Estes testes FALHAM hoje de propósito:
 * B4 - login com U+0000 no e-mail devolve 409 "Conflito com dados existentes" (Postgres recusa 0x00);
 * B5 - login aceita senha acima de 72 bytes quando os primeiros 72 bytes coincidem (truncamento do BCrypt).
 * Caracteres especiais vão como escape JSON para não depender do encoding do fonte.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LoginBordasRodada1IntegrationTest {

    private static final String NULO = "\\" + "u0000";
    /** "ç" (U+00E7) ocupa 2 bytes em UTF-8. */
    private static final String C_CEDILHA = "\\" + "u00e7";

    @Autowired
    MockMvc mvc;

    private void loginDa401Generico(String email, String senha) throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "senha": "%s"}
                                """.formatted(email, senha)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    void b4LoginComCaractereNuloNasPontasDoEmailExistenteDa401() throws Exception {
        String email = emailUnico();
        cadastrarEmpresa(mvc, "Empresa B4 pontas", email);

        loginDa401Generico(NULO + email, SENHA_PADRAO);
        loginDa401Generico(email + NULO, SENHA_PADRAO);
    }

    @Test
    void b4LoginComCaractereNuloNoMeioDoEmailDa401() throws Exception {
        String email = emailUnico();
        cadastrarEmpresa(mvc, "Empresa B4 meio", email);

        loginDa401Generico(email.replace("@", NULO + "@"), SENHA_PADRAO);
        // E-mail inexistente: mesma resposta.
        loginDa401Generico(NULO + emailUnico(), SENHA_PADRAO);
    }

    @Test
    void b5LoginComSenhaQueSoCoincideNosPrimeiros72BytesDa401() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa B5");
        String email = emailUnico();
        criarFuncionario(mvc, tokenDono, "Helena", email, C_CEDILHA.repeat(36)); // 72 bytes

        // 37 "ç" = 74 bytes: o cadastro recusa essa senha (400), então o login também não deveria aceitar.
        loginDa401Generico(email, C_CEDILHA.repeat(37));
        loginDa401Generico(email, C_CEDILHA.repeat(36) + "x");
    }
}
