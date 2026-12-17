package com.saas.validade.compartilhado.erro;

import com.jayway.jsonpath.JsonPath;
import com.saas.validade.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static com.saas.validade.ApiTestSupport.SENHA_PADRAO;
import static com.saas.validade.ApiTestSupport.cadastrarEmpresa;
import static com.saas.validade.ApiTestSupport.cadastroJson;
import static com.saas.validade.ApiTestSupport.emailUnico;
import static com.saas.validade.ApiTestSupport.novoUsuarioJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Entrega 2, T1: 400 de validação com campos e mensagens em português (RN30 a RN33, CA33 a CA36). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ErroValidacaoIntegrationTest {

    private static final String SENHA_BYTES =
            "A senha deve ter no máximo 72 bytes (letras acentuadas contam como 2)";

    @Autowired
    MockMvc mvc;

    @Test
    void ca33CadastroInvalidoListaTresCamposEmPortugues() throws Exception {
        String corpo = cadastro(cadastroJson("", "Ana", "x", "abc1234"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Confira os campos indicados."))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        Map<String, String> campos = JsonPath.read(corpo, "$.campos");
        assertThat(campos).containsExactlyInAnyOrderEntriesOf(Map.of(
                "nomeEmpresa", "Informe o nome da empresa",
                "email", "E-mail inválido",
                "senha", "A senha deve ter de 8 a 72 caracteres"));
    }

    @Test
    void ca33CamposVaziosUsamMensagemDeInformar() throws Exception {
        // "" quebra @NotBlank, @TextoVisivel e @Size(min) ao mesmo tempo: a prioridade escolhe NotBlank.
        cadastro(cadastroJson("", "", "", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nomeEmpresa").value("Informe o nome da empresa"))
                .andExpect(jsonPath("$.campos.nome").value("Informe o nome"))
                .andExpect(jsonPath("$.campos.email").value("Informe o e-mail"))
                .andExpect(jsonPath("$.campos.senha").value("Informe a senha"));
    }

    @Test
    void ca33TamanhoECaractereInvalidoTemMensagemPropria() throws Exception {
        String longo = "a".repeat(151);
        String emailLongo = "a".repeat(250) + "@x.com";
        cadastro(cadastroJson(longo, "Ana\\u0000", emailLongo, SENHA_PADRAO))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nomeEmpresa").value("O nome da empresa deve ter até 150 caracteres"))
                .andExpect(jsonPath("$.campos.nome").value("O nome tem caracteres inválidos"))
                .andExpect(jsonPath("$.campos.email").value("O e-mail deve ter até 254 caracteres"))
                .andExpect(jsonPath("$.campos.senha").doesNotExist());
    }

    @Test
    void ca34CriarFuncionarioComCamposInvalidosListaCadaCampo() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA34");

        mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson("", "sem-arroba", "curta")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.detail").value("Confira os campos indicados."))
                .andExpect(jsonPath("$.campos.length()").value(3))
                .andExpect(jsonPath("$.campos.nome").value("Informe o nome"))
                .andExpect(jsonPath("$.campos.email").value("E-mail inválido"))
                .andExpect(jsonPath("$.campos.senha").value("A senha deve ter de 8 a 72 caracteres"));
    }

    @Test
    void ca34LoginComCamposVaziosListaCadaCampo() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "", "senha": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.campos.length()").value(2))
                .andExpect(jsonPath("$.campos.email").value("Informe o e-mail"))
                .andExpect(jsonPath("$.campos.senha").value("Informe a senha"));
    }

    @Test
    void ca35SenhaDeSeteCaracteresNaoVoltaNaResposta() throws Exception {
        String senha = "Zq7#kWp";
        String corpo = cadastro(cadastroJson("Empresa CA35", "Ana", emailUnico(), senha))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.senha").value("A senha deve ter de 8 a 72 caracteres"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(corpo).doesNotContain(senha);
    }

    @Test
    void ca35SenhaAcimaDe72BytesNaoVoltaNaResposta() throws Exception {
        String senha = "ç".repeat(37); // 37 caracteres, 74 bytes
        String corpo = cadastro(cadastroJson("Empresa CA35", "Ana", emailUnico(), senha))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.senha").value(SENHA_BYTES))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(corpo).doesNotContain(senha).doesNotContain("çç");
    }

    @Test
    void ca35SenhaAcimaDe72BytesNaCriacaoDeFuncionarioNaoVoltaNaResposta() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA35 Funcionario");
        String senha = "ç".repeat(37);
        String corpo = mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson("Bruno", emailUnico(), senha)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.senha").value(SENHA_BYTES))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(corpo).doesNotContain("çç");
    }

    @Test
    void ca36CorpoMalformadoDaMensagemGeralSemCampos() throws Exception {
        assertCorpoIlegivel(cadastro("{"));
    }

    @Test
    void ca36CorpoVazioDaMensagemGeralSemCampos() throws Exception {
        assertCorpoIlegivel(cadastro(""));
    }

    @Test
    void ca36CorpoMalformadoNoLoginDaMensagemGeralSemCampos() throws Exception {
        assertCorpoIlegivel(mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": ")));
    }

    @Test
    void rn31ProdutoComNomeVazioListaCampoNome() throws Exception {
        String token = cadastrarEmpresa(mvc, "Empresa RN31");

        mvc.perform(post("/api/produtos").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "", "unidade": "UN"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.campos.nome").isString());
    }

    private ResultActions cadastro(String json) throws Exception {
        return mvc.perform(post("/api/auth/cadastro")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private static void assertCorpoIlegivel(ResultActions resultado) throws Exception {
        String corpo = resultado
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.detail").value("Não foi possível ler os dados enviados."))
                .andExpect(jsonPath("$.campos").doesNotExist())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(corpo).doesNotContainIgnoringCase("JSON")
                .doesNotContainIgnoringCase("Exception")
                .doesNotContainIgnoringCase("parse");
    }
}
