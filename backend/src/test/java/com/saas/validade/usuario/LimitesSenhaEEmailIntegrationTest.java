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
import static com.saas.validade.ApiTestSupport.cadastroJson;
import static com.saas.validade.ApiTestSupport.criarFuncionario;
import static com.saas.validade.ApiTestSupport.emailUnico;
import static com.saas.validade.ApiTestSupport.login;
import static com.saas.validade.ApiTestSupport.novoUsuarioJson;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * S4 (senha acima de 72 bytes do BCrypt) e B1 (e-mail com U+00A0) no cadastro e no login.
 * Caracteres especiais vão como escape JSON para não depender do encoding do fonte.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LimitesSenhaEEmailIntegrationTest {

    private static final String NBSP = "\\" + "u00a0";
    /** "ç" (U+00E7) ocupa 2 bytes em UTF-8. */
    private static final String C_CEDILHA = "\\" + "u00e7";

    @Autowired
    MockMvc mvc;

    @Test
    void criarFuncionarioComSenhaDe74BytesDa400() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa S4 74 bytes");

        mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson("Carla", emailUnico(), C_CEDILHA.repeat(37))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void criarFuncionarioComSenhaDe72BytesFuncionaEFazLogin() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa S4 72 bytes");
        String email = emailUnico();
        String senha = C_CEDILHA.repeat(36);

        criarFuncionario(mvc, tokenDono, "Davi", email, senha);
        login(mvc, email, senha);
    }

    @Test
    void cadastroComSenhaAcimaDe72BytesDa400() throws Exception {
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content(cadastroJson("Empresa S4 cadastro", "Eva", emailUnico(), C_CEDILHA.repeat(37))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginComSenhaAcimaDe72BytesDa401Generico() throws Exception {
        String email = emailUnico();
        cadastrarEmpresa(mvc, "Empresa S4 login", email);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "senha": "%s"}
                                """.formatted(email, C_CEDILHA.repeat(72))))
                .andExpect(status().isUnauthorized());
        // E-mail inexistente com senha longa: mesma resposta.
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "senha": "%s"}
                                """.formatted(emailUnico(), C_CEDILHA.repeat(72))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginComEmailComEspacoNaoQuebravelFunciona() throws Exception {
        String email = emailUnico();
        cadastrarEmpresa(mvc, "Empresa B1 login", email);

        login(mvc, NBSP + email.toUpperCase() + NBSP, SENHA_PADRAO);
    }

    @Test
    void cadastroComEmailDuplicadoMaisEspacoNaoQuebravelDa409() throws Exception {
        String email = emailUnico();
        cadastrarEmpresa(mvc, "Empresa B1 cadastro", email);

        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content(cadastroJson("Empresa B1 copia", "Fabio", email + NBSP, SENHA_PADRAO)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("E-mail já cadastrado"));
    }

    @Test
    void cadastroComNomeDaEmpresaInvisivelOuComNuloDa400() throws Exception {
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content(cadastroJson(NBSP, "Gabi", emailUnico(), SENHA_PADRAO)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content(cadastroJson("Mercado" + "\\" + "u0000", "Gabi", emailUnico(), SENHA_PADRAO)))
                .andExpect(status().isBadRequest());
    }
}
