package com.saas.validade;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Atalhos para testes de API. E-mails únicos por chamada evitam limpar o banco entre testes. */
public final class ApiTestSupport {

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
        String corpo = mvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cadastroJson(nomeEmpresa, "Dono " + nomeEmpresa, emailUnico(), "senha-segura-123")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(corpo, "$.token");
    }
}
