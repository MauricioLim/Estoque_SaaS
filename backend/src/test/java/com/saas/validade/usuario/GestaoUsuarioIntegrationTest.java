package com.saas.validade.usuario;

import com.saas.validade.TestcontainersConfiguration;
import com.saas.validade.compartilhado.seguranca.TenantContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import static com.saas.validade.ApiTestSupport.SENHA_PADRAO;
import static com.saas.validade.ApiTestSupport.cadastrarEmpresa;
import static com.saas.validade.ApiTestSupport.criarFuncionario;
import static com.saas.validade.ApiTestSupport.emailUnico;
import static com.saas.validade.ApiTestSupport.login;
import static com.saas.validade.ApiTestSupport.novoUsuarioJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Criação de funcionário pelo DONO: POST /api/usuarios. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class GestaoUsuarioIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtDecoder jwtDecoder;

    @Test
    void ca1DonoCriaFuncionarioSemDevolverSenha() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA1");
        String email = emailUnico();

        mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson("Bruno", email, SENHA_PADRAO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Bruno"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.papel").value("FUNCIONARIO"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    void ca2FuncionarioFazLoginComPapelFuncionarioEEmpresaDoDono() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA2");
        String email = emailUnico();
        Long id = criarFuncionario(mvc, tokenDono, "Carla", email, "senha-inicial-1");

        String tokenFuncionario = login(mvc, email, "senha-inicial-1");

        Jwt jwtDono = jwtDecoder.decode(tokenDono.substring("Bearer ".length()));
        Jwt jwtFuncionario = jwtDecoder.decode(tokenFuncionario.substring("Bearer ".length()));
        assertThat(jwtFuncionario.getSubject()).isEqualTo(id.toString());
        assertThat(jwtFuncionario.<String>getClaim(TenantContext.CLAIM_PAPEL)).isEqualTo("FUNCIONARIO");
        assertThat(((Number) jwtFuncionario.getClaim(TenantContext.CLAIM_EMPRESA_ID)).longValue())
                .isEqualTo(((Number) jwtDono.getClaim(TenantContext.CLAIM_EMPRESA_ID)).longValue());
    }

    @Test
    void ca3PapelEnviadoNoCorpoEIgnorado() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA3");

        mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Davi", "email": "%s", "senha": "%s", "papel": "DONO"}
                                """.formatted(emailUnico(), SENHA_PADRAO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.papel").value("FUNCIONARIO"));
    }

    @Test
    void ca4EmailUsadoEmOutraEmpresaRetorna409ENadaECriado() throws Exception {
        String emailDeB = emailUnico();
        cadastrarEmpresa(mvc, "Empresa CA4 B", emailDeB);
        String tokenDonoA = cadastrarEmpresa(mvc, "Empresa CA4 A");

        mvc.perform(post("/api/usuarios").header("Authorization", tokenDonoA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson("Ana", "  " + emailDeB.toUpperCase() + " ", SENHA_PADRAO)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("E-mail já cadastrado"));

        mvc.perform(get("/api/usuarios").header("Authorization", tokenDonoA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void ca6DadosInvalidosRetornam400ENadaECriado() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA6");

        String[] invalidos = {
                novoUsuarioJson("Eva", emailUnico(), "a".repeat(7)),
                novoUsuarioJson("Eva", emailUnico(), "a".repeat(73)),
                novoUsuarioJson("", emailUnico(), SENHA_PADRAO),
                """
                {"email": "%s", "senha": "%s"}
                """.formatted(emailUnico(), SENHA_PADRAO),
                novoUsuarioJson("Eva", "nao-e-email", SENHA_PADRAO),
                novoUsuarioJson("Eva", "   ", SENHA_PADRAO)
        };
        for (String corpo : invalidos) {
            mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(corpo))
                    .andExpect(status().isBadRequest());
        }

        mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].papel").value("DONO"));
    }
}
