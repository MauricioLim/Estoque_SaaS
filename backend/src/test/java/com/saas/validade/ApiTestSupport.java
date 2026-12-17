package com.saas.validade;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Atalhos para testes de API. E-mails únicos por chamada evitam limpar o banco entre testes. */
public final class ApiTestSupport {

    public static final String SENHA_PADRAO = "senha-segura-123";

    private ApiTestSupport() {
    }

    public static String emailUnico() {
        return "teste-" + UUID.randomUUID() + "@exemplo.com";
    }

    public static String cadastroJson(String nomeEmpresa, String nome, String email, String senha) {
        return """
                {"nomeEmpresa": "%s", "nome": "%s", "email": "%s", "senha": "%s"}
                """.formatted(nomeEmpresa, nome, email, senha);
    }

    /** Cadastra uma empresa com seu dono e devolve o header Authorization pronto. */
    public static String cadastrarEmpresa(MockMvc mvc, String nomeEmpresa) throws Exception {
        return cadastrarEmpresa(mvc, nomeEmpresa, emailUnico());
    }

    /** Igual ao anterior, com o e-mail do dono escolhido pelo teste. A senha é {@link #SENHA_PADRAO}. */
    public static String cadastrarEmpresa(MockMvc mvc, String nomeEmpresa, String email) throws Exception {
        String corpo = mvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cadastroJson(nomeEmpresa, "Dono " + nomeEmpresa, email, SENHA_PADRAO)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(corpo, "$.token");
    }

    public static String novoUsuarioJson(String nome, String email, String senha) {
        return """
                {"nome": "%s", "email": "%s", "senha": "%s"}
                """.formatted(nome, email, senha);
    }

    /** O DONO (tokenDono) cria um funcionário na própria empresa. Devolve o id criado. */
    public static Long criarFuncionario(MockMvc mvc, String tokenDono, String nome, String email, String senha)
            throws Exception {
        String corpo = mvc.perform(post("/api/usuarios")
                        .header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson(nome, email, senha)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    /** Faz login e devolve o header Authorization pronto ("Bearer ..."). */
    public static String login(MockMvc mvc, String email, String senha) throws Exception {
        String corpo = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "senha": "%s"}
                                """.formatted(email, senha)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(corpo, "$.token");
    }
}
