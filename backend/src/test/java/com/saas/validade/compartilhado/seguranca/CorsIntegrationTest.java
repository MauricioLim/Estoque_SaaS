package com.saas.validade.compartilhado.seguranca;

import com.saas.validade.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import static com.saas.validade.ApiTestSupport.cadastrarEmpresa;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** RN34, CA43 (parte da API), CA44 e CA45: CORS com a origem padrão, sem CORS_ALLOWED_ORIGINS definida. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CorsIntegrationTest {

    static final String ORIGEM_PADRAO = "http://localhost:5173";
    static final String ORIGEM_MALICIOSA = "http://malicioso.exemplo";
    static final String ALLOW_ORIGIN = "Access-Control-Allow-Origin";

    @Autowired
    MockMvc mvc;

    @Test
    void preflightDoLoginComOrigemPadraoLiberaSoEssaOrigem() throws Exception {
        MockHttpServletResponse resposta = mvc.perform(options("/api/auth/login")
                        .header("Origin", ORIGEM_PADRAO)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        assertThat(resposta.getHeader(ALLOW_ORIGIN)).isEqualTo(ORIGEM_PADRAO);
        assertThat(resposta.getHeader("Access-Control-Allow-Methods"))
                .isEqualTo("GET,POST,PUT,PATCH,DELETE,OPTIONS");
        assertThat(resposta.getHeader("Access-Control-Allow-Headers")).isEqualToIgnoringCase("content-type");
        assertThat(resposta.getHeader("Access-Control-Max-Age")).isEqualTo("3600");
        // Sem cookies: o token vai no header Authorization.
        assertThat(resposta.getHeader("Access-Control-Allow-Credentials")).isNull();
    }

    @Test
    void preflightDeRotaProtegidaPassaAntesDaAutenticacaoEAceitaAuthorization() throws Exception {
        MockHttpServletResponse resposta = mvc.perform(options("/api/usuarios")
                        .header("Origin", ORIGEM_PADRAO)
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        assertThat(resposta.getHeader(ALLOW_ORIGIN)).isEqualTo(ORIGEM_PADRAO);
        assertThat(resposta.getHeader("Access-Control-Allow-Headers")).isEqualToIgnoringCase("authorization");
    }

    @Test
    void chamadaRealAoMeComTokenEOrigemPadraoTrazOCabecalho() throws Exception {
        String token = cadastrarEmpresa(mvc, "Mercado Cors");

        MockHttpServletResponse resposta = mvc.perform(get("/api/me")
                        .header("Authorization", token)
                        .header("Origin", ORIGEM_PADRAO))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        assertThat(resposta.getHeader(ALLOW_ORIGIN)).isEqualTo(ORIGEM_PADRAO);
    }

    @Test
    void preflightComOrigemNaoConfiguradaDa403SemCabecalho() throws Exception {
        MockHttpServletResponse resposta = mvc.perform(options("/api/auth/login")
                        .header("Origin", ORIGEM_MALICIOSA)
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andReturn().getResponse();

        assertThat(resposta.getHeader(ALLOW_ORIGIN)).isNull();
    }

    @Test
    void chamadaRealComOrigemNaoConfiguradaDa403SemCabecalho() throws Exception {
        MockHttpServletResponse resposta = mvc.perform(post("/api/auth/login")
                        .header("Origin", ORIGEM_MALICIOSA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "alguem@exemplo.com", "senha": "senha-segura-123"}
                                """))
                .andExpect(status().isForbidden())
                .andReturn().getResponse();

        assertThat(resposta.getHeader(ALLOW_ORIGIN)).isNull();
    }

    @Test
    void nenhumaRespostaLiberaQualquerOrigem() throws Exception {
        String token = cadastrarEmpresa(mvc, "Mercado Asterisco");
        MockHttpServletResponse[] respostas = {
                mvc.perform(options("/api/auth/login")
                        .header("Origin", ORIGEM_PADRAO)
                        .header("Access-Control-Request-Method", "POST")).andReturn().getResponse(),
                mvc.perform(options("/api/auth/login")
                        .header("Origin", ORIGEM_MALICIOSA)
                        .header("Access-Control-Request-Method", "POST")).andReturn().getResponse(),
                mvc.perform(get("/api/me")
                        .header("Authorization", token)
                        .header("Origin", ORIGEM_PADRAO)).andReturn().getResponse(),
                mvc.perform(get("/api/me")
                        .header("Authorization", token)
                        .header("Origin", ORIGEM_MALICIOSA)).andReturn().getResponse(),
                mvc.perform(get("/api/me")
                        .header("Origin", ORIGEM_PADRAO)).andReturn().getResponse(),
        };

        for (MockHttpServletResponse resposta : respostas) {
            assertThat(resposta.getHeaders(ALLOW_ORIGIN)).doesNotContain("*");
        }
    }
}
