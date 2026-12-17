package com.saas.validade.usuario;

import com.jayway.jsonpath.JsonPath;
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
import org.springframework.test.web.servlet.ResultActions;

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

/** Gestão de usuários pelo DONO: criar, listar, desativar e reativar. */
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

    @Test
    void ca5EmailDeUsuarioInativoRetorna409() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA5");
        String email = emailUnico();
        Long id = criarFuncionario(mvc, tokenDono, "Joao", email, SENHA_PADRAO);
        desativar(tokenDono, id).andExpect(status().isOk());

        mvc.perform(post("/api/usuarios").header("Authorization", tokenDono)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson("Outro Joao", email, SENHA_PADRAO)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("E-mail já cadastrado"));

        mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void ca7ListaTodosOrdenadosPorNomeComSituacao() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa X");
        criarFuncionario(mvc, tokenDono, "Bruno", emailUnico(), SENHA_PADRAO);
        Long idCarla = criarFuncionario(mvc, tokenDono, "Carla", emailUnico(), SENHA_PADRAO);
        desativar(tokenDono, idCarla).andExpect(status().isOk());

        mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].nome").value("Bruno"))
                .andExpect(jsonPath("$[0].ativo").value(true))
                .andExpect(jsonPath("$[1].nome").value("Carla"))
                .andExpect(jsonPath("$[1].ativo").value(false))
                .andExpect(jsonPath("$[2].nome").value("Dono Empresa X"))
                .andExpect(jsonPath("$[2].papel").value("DONO"))
                .andExpect(jsonPath("$[2].ativo").value(true));
    }

    @Test
    void ca8EmpresaNovaListaSoODono() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA8");

        mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Dono Empresa CA8"))
                .andExpect(jsonPath("$[0].papel").value("DONO"))
                .andExpect(jsonPath("$[0].ativo").value(true));
    }

    @Test
    void ca10DesativarFuncionarioRetorna200EContinuaNaListaComoInativo() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA10");
        Long id = criarFuncionario(mvc, tokenDono, "Bruno", emailUnico(), SENHA_PADRAO);

        desativar(tokenDono, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.ativo").value(false))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());

        mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].nome").value("Bruno"))
                .andExpect(jsonPath("$[0].ativo").value(false));
    }

    @Test
    void ca11LoginDeDesativadoRetorna401ComMesmaMensagemDeSenhaErrada() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA11");
        String email = emailUnico();
        Long id = criarFuncionario(mvc, tokenDono, "Bruno", email, SENHA_PADRAO);

        String detailSenhaErrada = detail(tentarLogin(email, "senha-errada-999")
                .andExpect(status().isUnauthorized()));

        desativar(tokenDono, id).andExpect(status().isOk());

        String detailInativo = detail(tentarLogin(email, SENHA_PADRAO)
                .andExpect(status().isUnauthorized()));
        assertThat(detailInativo).isNotBlank().isEqualTo(detailSenhaErrada);
    }

    @Test
    void ca12DonoNaoDesativaASiMesmoEContinuaFazendoLogin() throws Exception {
        String emailDono = emailUnico();
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA12", emailDono);
        Long idDono = idDoDono(tokenDono);

        desativar(tokenDono, idDono)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("O dono da empresa não pode ser desativado"));

        mvc.perform(get("/api/usuarios/{id}", idDono).header("Authorization", tokenDono))
                .andExpect(jsonPath("$.ativo").value(true));
        tentarLogin(emailDono, SENHA_PADRAO).andExpect(status().isOk());
    }

    @Test
    void ca13DesativarDuasVezesRetorna200EContinuaInativo() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA13");
        Long id = criarFuncionario(mvc, tokenDono, "Bruno", emailUnico(), SENHA_PADRAO);

        desativar(tokenDono, id).andExpect(status().isOk());
        desativar(tokenDono, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    void ca14IdInexistenteRetorna404() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA14");

        desativar(tokenDono, Long.MAX_VALUE)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Usuário não encontrado"));
        reativar(tokenDono, Long.MAX_VALUE)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Usuário não encontrado"));
    }

    @Test
    void ca15ReativarDevolveOLoginComASenhaOriginal() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA15");
        String email = emailUnico();
        Long id = criarFuncionario(mvc, tokenDono, "Bruno", email, "senha-original-1");
        desativar(tokenDono, id).andExpect(status().isOk());
        tentarLogin(email, "senha-original-1").andExpect(status().isUnauthorized());

        reativar(tokenDono, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));

        tentarLogin(email, "senha-original-1").andExpect(status().isOk());
    }

    @Test
    void ca16ReativarQuemJaEstaAtivoRetorna200SemMudanca() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA16");
        String email = emailUnico();
        Long id = criarFuncionario(mvc, tokenDono, "Bruno", email, SENHA_PADRAO);

        reativar(tokenDono, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("Bruno"))
                .andExpect(jsonPath("$.papel").value("FUNCIONARIO"))
                .andExpect(jsonPath("$.ativo").value(true));
        tentarLogin(email, SENHA_PADRAO).andExpect(status().isOk());
    }

    private ResultActions desativar(String token, Long id) throws Exception {
        return mvc.perform(post("/api/usuarios/{id}/desativar", id).header("Authorization", token));
    }

    private ResultActions reativar(String token, Long id) throws Exception {
        return mvc.perform(post("/api/usuarios/{id}/reativar", id).header("Authorization", token));
    }

    private ResultActions tentarLogin(String email, String senha) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "senha": "%s"}
                        """.formatted(email, senha)));
    }

    private static String detail(ResultActions resultado) throws Exception {
        return JsonPath.read(resultado.andReturn().getResponse().getContentAsString(), "$.detail");
    }

    /** Logo após o cadastro, a lista da empresa tem só o DONO. */
    private Long idDoDono(String tokenDono) throws Exception {
        String lista = mvc.perform(get("/api/usuarios").header("Authorization", tokenDono))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(lista, "$[0].id")).longValue();
    }
}
