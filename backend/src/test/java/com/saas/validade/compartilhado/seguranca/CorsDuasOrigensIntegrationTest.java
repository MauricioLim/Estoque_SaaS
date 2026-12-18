package com.saas.validade.compartilhado.seguranca;

import com.saas.validade.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RN34 e decisão 4: CORS_ALLOWED_ORIGINS com duas origens separadas por vírgula (e espaço) vira uma lista.
 * Define a variável (não app.cors.origens) para passar pelo mesmo placeholder do application.yml.
 */
@SpringBootTest(properties = "CORS_ALLOWED_ORIGINS=http://localhost:5173, http://192.168.0.10:5173")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CorsDuasOrigensIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    CorsProperties corsProperties;

    @Test
    void listaSeparadaPorVirgulaViraDuasOrigensLimpas() {
        assertThat(corsProperties.origens()).containsExactly("http://localhost:5173", "http://192.168.0.10:5173");
    }

    @Test
    void segundaOrigemTambemEAceita() throws Exception {
        MockHttpServletResponse resposta = preflight("http://192.168.0.10:5173")
                .andExpect(status().isOk())
                .andReturn().getResponse();

        assertThat(resposta.getHeader("Access-Control-Allow-Origin")).isEqualTo("http://192.168.0.10:5173");
    }

    @Test
    void primeiraOrigemContinuaAceitaEOutraNao() throws Exception {
        preflight("http://localhost:5173").andExpect(status().isOk());

        MockHttpServletResponse recusada = preflight("http://192.168.0.11:5173")
                .andExpect(status().isForbidden())
                .andReturn().getResponse();
        assertThat(recusada.getHeader("Access-Control-Allow-Origin")).isNull();
    }

    private ResultActions preflight(String origem) throws Exception {
        return mvc.perform(options("/api/auth/login")
                .header("Origin", origem)
                .header("Access-Control-Request-Method", "POST"));
    }
}
