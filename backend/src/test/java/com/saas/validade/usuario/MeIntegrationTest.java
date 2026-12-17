package com.saas.validade.usuario;

import com.jayway.jsonpath.JsonPath;
import com.saas.validade.TestcontainersConfiguration;
import com.saas.validade.compartilhado.seguranca.TenantContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static com.saas.validade.ApiTestSupport.SENHA_PADRAO;
import static com.saas.validade.ApiTestSupport.cadastrarEmpresa;
import static com.saas.validade.ApiTestSupport.criarFuncionario;
import static com.saas.validade.ApiTestSupport.emailUnico;
import static com.saas.validade.ApiTestSupport.login;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** GET /api/me: dados do próprio usuário e da própria empresa (RN11, RN12, ADR 0004). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MeIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    JwtEncoder jwtEncoder;

    @Test
    void ca18DonoRecebeOsPropriosDadosEAEmpresa() throws Exception {
        String email = emailUnico();
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA18", email);
        Jwt jwt = decodificar(tokenDono);

        mvc.perform(get("/api/me").header("Authorization", tokenDono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.id").value(Long.valueOf(jwt.getSubject())))
                .andExpect(jsonPath("$.usuario.nome").value("Dono Empresa CA18"))
                .andExpect(jsonPath("$.usuario.email").value(email))
                .andExpect(jsonPath("$.usuario.papel").value("DONO"))
                .andExpect(jsonPath("$.usuario.ativo").value(true))
                .andExpect(jsonPath("$.empresa.id").value(empresaId(jwt)))
                .andExpect(jsonPath("$.empresa.nome").value("Empresa CA18"));
    }

    @Test
    void ca19FuncionarioRecebeOsPropriosDadosEAEmpresaDoDono() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA19");
        String email = emailUnico();
        Long id = criarFuncionario(mvc, tokenDono, "Bruno", email, SENHA_PADRAO);
        String tokenFuncionario = login(mvc, email, SENHA_PADRAO);

        mvc.perform(get("/api/me").header("Authorization", tokenFuncionario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.id").value(id))
                .andExpect(jsonPath("$.usuario.nome").value("Bruno"))
                .andExpect(jsonPath("$.usuario.email").value(email))
                .andExpect(jsonPath("$.usuario.papel").value("FUNCIONARIO"))
                .andExpect(jsonPath("$.usuario.ativo").value(true))
                .andExpect(jsonPath("$.empresa.id").value(empresaId(decodificar(tokenDono))))
                .andExpect(jsonPath("$.empresa.nome").value("Empresa CA19"));
    }

    @Test
    void ca20RespostaNaoTemSenhaNemOutrasChaves() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA20");

        String corpo = mvc.perform(get("/api/me").header("Authorization", tokenDono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.senha").doesNotExist())
                .andExpect(jsonPath("$.usuario.senhaHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        Map<String, Object> raiz = JsonPath.read(corpo, "$");
        assertThat(raiz).containsOnlyKeys("usuario", "empresa");
        Map<String, Object> usuario = JsonPath.read(corpo, "$.usuario");
        assertThat(usuario).containsOnlyKeys("id", "nome", "email", "papel", "ativo");
        Map<String, Object> empresa = JsonPath.read(corpo, "$.empresa");
        assertThat(empresa).containsOnlyKeys("id", "nome");
    }

    @Test
    void ca21SemTokenTokenInvalidoOuExpiradoRetornam401() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA21");
        Jwt valido = decodificar(tokenDono);

        // Mesmas claims do TokenService, já expirado. Uma hora atrás passa da tolerância de 60s do decoder.
        Instant agora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("validade")
                .issuedAt(agora.minus(Duration.ofHours(2)))
                .expiresAt(agora.minus(Duration.ofHours(1)))
                .subject(valido.getSubject())
                .claim(TenantContext.CLAIM_EMPRESA_ID, empresaId(valido))
                .claim(TenantContext.CLAIM_PAPEL, "DONO")
                .build();
        String expirado = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                claims)).getTokenValue();

        mvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + expirado))
                .andExpect(status().isUnauthorized());
        // Controle: o token válido do mesmo usuário passa.
        mvc.perform(get("/api/me").header("Authorization", tokenDono))
                .andExpect(status().isOk());
    }

    @Test
    void ca24FuncionarioDeARecebeAEmpresaA() throws Exception {
        String tokenDonoA = cadastrarEmpresa(mvc, "Empresa CA24 A");
        String tokenDonoB = cadastrarEmpresa(mvc, "Empresa CA24 B");
        String emailA = emailUnico();
        criarFuncionario(mvc, tokenDonoA, "Funcionario A", emailA, SENHA_PADRAO);
        criarFuncionario(mvc, tokenDonoB, "Funcionario B", emailUnico(), SENHA_PADRAO);
        String tokenFuncionarioA = login(mvc, emailA, SENHA_PADRAO);
        Long empresaA = empresaId(decodificar(tokenDonoA));
        Long empresaB = empresaId(decodificar(tokenDonoB));
        assertThat(empresaA).isNotEqualTo(empresaB);

        mvc.perform(get("/api/me").header("Authorization", tokenFuncionarioA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.nome").value("Funcionario A"))
                .andExpect(jsonPath("$.empresa.id").value(empresaA))
                .andExpect(jsonPath("$.empresa.nome").value("Empresa CA24 A"));
    }

    @Test
    void ca27FuncionarioDesativadoComTokenAindaValidoRecebe401() throws Exception {
        String tokenDono = cadastrarEmpresa(mvc, "Empresa CA27");
        String email = emailUnico();
        Long id = criarFuncionario(mvc, tokenDono, "Carla", email, SENHA_PADRAO);
        String tokenFuncionario = login(mvc, email, SENHA_PADRAO);
        mvc.perform(get("/api/me").header("Authorization", tokenFuncionario))
                .andExpect(status().isOk());

        mvc.perform(post("/api/usuarios/{id}/desativar", id).header("Authorization", tokenDono))
                .andExpect(status().isOk());

        mvc.perform(get("/api/me").header("Authorization", tokenFuncionario))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Sessão inválida. Faça login novamente."));
    }

    private Jwt decodificar(String header) {
        return jwtDecoder.decode(header.substring("Bearer ".length()));
    }

    private static Long empresaId(Jwt jwt) {
        return ((Number) jwt.getClaim(TenantContext.CLAIM_EMPRESA_ID)).longValue();
    }
}
