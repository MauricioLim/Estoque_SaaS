package com.saas.validade.compartilhado.erro;

import com.saas.validade.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import static com.saas.validade.ApiTestSupport.cadastrarEmpresa;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * QA da Entrega 2, bug B2 do qa.md.
 * RN32: "A resposta de erro nunca repete o valor enviado." RN30: o texto geral do erro fica em português.
 * Um id não numérico no caminho cai no tratamento padrão do Spring (classe base do ApiExceptionHandler),
 * que respondia "Failed to convert 'id' with value: '...'", em inglês e repetindo o valor.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ErroSemEcoDoValorIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void bugB2IdNaoNumericoNoCaminhoNaoRepeteOValorEFicaEmPortugues() throws Exception {
        String dono = cadastrarEmpresa(mvc, "Mercado Eco");
        String valor = "valor-enviado-qa";

        MockHttpServletResponse resposta = mvc.perform(post("/api/usuarios/" + valor + "/desativar")
                        .header("Authorization", dono))
                .andReturn().getResponse();

        String corpo = resposta.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(resposta.getStatus()).isEqualTo(400);
        assertThat(corpo).doesNotContain(valor);
        assertThat(corpo).doesNotContain("Failed to convert");
        assertThat(corpo).contains("\"detail\":\"Parâmetro inválido.\"");
    }

    @Test
    void parametroDeConsultaNaoNumericoNaoRepeteOValor() throws Exception {
        String dono = cadastrarEmpresa(mvc, "Mercado Eco Consulta");
        String valor = "pagina-enviada-qa";

        MockHttpServletResponse resposta = mvc.perform(get("/api/produtos").param("pagina", valor)
                        .header("Authorization", dono))
                .andReturn().getResponse();

        String corpo = corpo(resposta);
        assertThat(resposta.getStatus()).isEqualTo(400);
        assertThat(corpo).doesNotContain(valor).doesNotContain("pagina");
        assertThat(corpo).contains("\"detail\":\"Parâmetro inválido.\"");
    }

    @Test
    void contentTypeErradoResponde415SemRepetirOTipoEmPortugues() throws Exception {
        String tipo = "application/x-tipo-enviado-qa";

        MockHttpServletResponse resposta = mvc.perform(post("/api/auth/login")
                        .contentType(tipo).content("qualquer"))
                .andReturn().getResponse();

        String corpo = corpo(resposta);
        assertThat(resposta.getStatus()).isEqualTo(415);
        assertThat(corpo).doesNotContain("x-tipo-enviado-qa").doesNotContain("not supported");
        assertThat(corpo).contains("\"detail\":\"Formato de dados não suportado. Envie JSON.\"");
    }

    @Test
    void metodoErradoResponde405SemRepetirOMetodoEmPortugues() throws Exception {
        String dono = cadastrarEmpresa(mvc, "Mercado Eco Metodo");

        MockHttpServletResponse resposta = mvc.perform(put("/api/me").header("Authorization", dono))
                .andReturn().getResponse();

        String corpo = corpo(resposta);
        assertThat(resposta.getStatus()).isEqualTo(405);
        assertThat(corpo).doesNotContain("PUT").doesNotContain("not supported");
        assertThat(corpo).contains("\"detail\":\"Método não permitido para este endereço.\"");
        assertThat(resposta.getHeader("Allow")).contains("GET");
    }

    @Test
    void rotaInexistenteResponde404SemRepetirOCaminho() throws Exception {
        String dono = cadastrarEmpresa(mvc, "Mercado Eco Rota");

        MockHttpServletResponse resposta = mvc.perform(get("/api/rota-enviada-qa").header("Authorization", dono))
                .andReturn().getResponse();

        String corpo = corpo(resposta);
        assertThat(resposta.getStatus()).isEqualTo(404);
        assertThat(corpo).doesNotContain("rota-enviada-qa").doesNotContain("static resource");
        assertThat(corpo).contains("\"detail\":\"Recurso não encontrado.\"");
    }

    private static String corpo(MockHttpServletResponse resposta) throws Exception {
        return resposta.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }
}
