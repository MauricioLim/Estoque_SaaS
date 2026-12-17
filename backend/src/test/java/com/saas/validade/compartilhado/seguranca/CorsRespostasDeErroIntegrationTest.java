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
import org.springframework.test.web.servlet.RequestBuilder;

import static com.saas.validade.ApiTestSupport.SENHA_PADRAO;
import static com.saas.validade.ApiTestSupport.cadastrarEmpresa;
import static com.saas.validade.ApiTestSupport.criarFuncionario;
import static com.saas.validade.ApiTestSupport.emailUnico;
import static com.saas.validade.ApiTestSupport.login;
import static com.saas.validade.ApiTestSupport.novoUsuarioJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * QA da Entrega 2. O front só consegue ler uma resposta de erro se ela trouxer Access-Control-Allow-Origin.
 * Sem o cabeçalho, o navegador entrega um erro de rede, e o app mostraria "Sem conexão" no lugar de:
 * "Sua sessão terminou" (401, CA15/CA17), "sem permissão" (403, CA20), o erro por campo (400, CA37)
 * e "E-mail já cadastrado" (409, CA3/CA25).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CorsRespostasDeErroIntegrationTest {

    static final String ORIGEM = "http://localhost:5173";
    static final String ALLOW_ORIGIN = "Access-Control-Allow-Origin";

    @Autowired
    MockMvc mvc;

    private MockHttpServletResponse executar(RequestBuilder requisicao, int statusEsperado) throws Exception {
        MockHttpServletResponse resposta = mvc.perform(requisicao).andReturn().getResponse();
        assertThat(resposta.getStatus()).isEqualTo(statusEsperado);
        assertThat(resposta.getHeader(ALLOW_ORIGIN)).isEqualTo(ORIGEM);
        return resposta;
    }

    @Test
    void ca17TokenAdulteradoDa401ComCorpoVazioECabecalhoCors() throws Exception {
        String token = cadastrarEmpresa(mvc, "Mercado Cors 401");
        MockHttpServletResponse resposta = executar(get("/api/me")
                .header("Origin", ORIGEM)
                .header("Authorization", token + "x"), 401);
        assertThat(resposta.getContentAsString()).isEmpty();
    }

    @Test
    void semTokenDa401ComCabecalhoCors() throws Exception {
        executar(get("/api/usuarios").header("Origin", ORIGEM), 401);
    }

    @Test
    void ca16FuncionarioDesativadoDa401ComMensagemECabecalhoCors() throws Exception {
        String dono = cadastrarEmpresa(mvc, "Mercado Cors Desativado");
        String email = emailUnico();
        Long id = criarFuncionario(mvc, dono, "Func Cors", email, SENHA_PADRAO);
        String tokenFuncionario = login(mvc, email, SENHA_PADRAO);
        mvc.perform(post("/api/usuarios/" + id + "/desativar").header("Authorization", dono));

        MockHttpServletResponse resposta = executar(get("/api/me")
                .header("Origin", ORIGEM)
                .header("Authorization", tokenFuncionario), 401);
        assertThat(resposta.getContentAsString()).contains("Sessão inválida");
    }

    @Test
    void ca20FuncionarioNaTelaDeUsuariosDa403ComCabecalhoCors() throws Exception {
        String dono = cadastrarEmpresa(mvc, "Mercado Cors 403");
        String email = emailUnico();
        criarFuncionario(mvc, dono, "Func Cors 403", email, SENHA_PADRAO);
        String tokenFuncionario = login(mvc, email, SENHA_PADRAO);

        executar(get("/api/usuarios").header("Origin", ORIGEM).header("Authorization", tokenFuncionario), 403);
    }

    @Test
    void ca7LoginErradoDa401ComCabecalhoCors() throws Exception {
        executar(post("/api/auth/login")
                .header("Origin", ORIGEM)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "senha": "senha-errada-123"}
                        """.formatted(emailUnico())), 401);
    }

    @Test
    void ca37ErroDeValidacaoDa400ComCabecalhoCors() throws Exception {
        String dono = cadastrarEmpresa(mvc, "Mercado Cors 400");
        MockHttpServletResponse resposta = executar(post("/api/usuarios")
                .header("Origin", ORIGEM)
                .header("Authorization", dono)
                .contentType(MediaType.APPLICATION_JSON)
                .content(novoUsuarioJson("Ana", "qa@b..c", SENHA_PADRAO)), 400);
        assertThat(resposta.getContentAsString()).contains("\"email\":\"E-mail inválido\"");
    }

    @Test
    void ca25EmailRepetidoDa409ComCabecalhoCors() throws Exception {
        String dono = cadastrarEmpresa(mvc, "Mercado Cors 409");
        String email = emailUnico();
        criarFuncionario(mvc, dono, "Func Cors 409", email, SENHA_PADRAO);

        executar(post("/api/usuarios")
                .header("Origin", ORIGEM)
                .header("Authorization", dono)
                .contentType(MediaType.APPLICATION_JSON)
                .content(novoUsuarioJson("Outro", "  " + email.toUpperCase() + " ", SENHA_PADRAO)), 409);
    }
}
