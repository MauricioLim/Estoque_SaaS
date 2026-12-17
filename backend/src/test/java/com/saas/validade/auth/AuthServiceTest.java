package com.saas.validade.auth;

import com.saas.validade.auth.dto.CadastroRequest;
import com.saas.validade.auth.dto.LoginRequest;
import com.saas.validade.auth.dto.TokenResponse;
import com.saas.validade.compartilhado.erro.ConflitoException;
import com.saas.validade.compartilhado.erro.CredenciaisInvalidasException;
import com.saas.validade.empresa.Empresa;
import com.saas.validade.empresa.EmpresaRepository;
import com.saas.validade.usuario.Papel;
import com.saas.validade.usuario.Usuario;
import com.saas.validade.usuario.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock EmpresaRepository empresas;
    @Mock UsuarioRepository usuarios;
    @Mock PasswordEncoder passwordEncoder;
    @Mock TokenService tokens;
    @InjectMocks AuthService service;

    private final TokenResponse token = new TokenResponse("t", "Bearer", 60);

    @Test
    void cadastroCriaDonoComEmailNormalizadoESenhaCriptografada() {
        when(usuarios.existsByEmail("ana@exemplo.com")).thenReturn(false);
        when(empresas.save(any())).thenAnswer(i -> i.getArgument(0));
        when(usuarios.save(any())).thenAnswer(i -> i.getArgument(0));
        when(passwordEncoder.encode("senha-123")).thenReturn("hash");
        when(tokens.gerar(any())).thenReturn(token);

        TokenResponse resposta = service.cadastrar(
                new CadastroRequest(" Mercadinho ", " Ana ", " Ana@Exemplo.com ", "senha-123"));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        Usuario salvo = captor.getValue();
        assertThat(salvo.getEmail()).isEqualTo("ana@exemplo.com");
        assertThat(salvo.getNome()).isEqualTo("Ana");
        assertThat(salvo.getSenhaHash()).isEqualTo("hash");
        assertThat(salvo.getPapel()).isEqualTo(Papel.DONO);
        assertThat(salvo.getEmpresa().getNome()).isEqualTo("Mercadinho");
        assertThat(resposta).isEqualTo(token);
    }

    @Test
    void cadastroComEmailExistenteLancaConflito() {
        when(usuarios.existsByEmail("ana@exemplo.com")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(
                new CadastroRequest("Mercadinho", "Ana", "ana@exemplo.com", "senha-123")))
                .isInstanceOf(ConflitoException.class);
        verify(empresas, never()).save(any());
    }

    @Test
    void loginComSenhaErradaLancaCredenciaisInvalidas() {
        when(usuarios.findByEmail("ana@exemplo.com")).thenReturn(Optional.of(usuarioAtivo()));
        when(passwordEncoder.matches("errada", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest("ana@exemplo.com", "errada")))
                .isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    void loginComEmailInexistenteLancaCredenciaisInvalidas() {
        when(usuarios.findByEmail("ninguem@exemplo.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("ninguem@exemplo.com", "x")))
                .isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    void loginValidoDevolveToken() {
        Usuario usuario = usuarioAtivo();
        when(usuarios.findByEmail("ana@exemplo.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senha-123", "hash")).thenReturn(true);
        when(tokens.gerar(usuario)).thenReturn(token);

        assertThat(service.login(new LoginRequest("ANA@exemplo.com", "senha-123"))).isEqualTo(token);
    }

    private static Usuario usuarioAtivo() {
        return new Usuario(new Empresa("Mercadinho"), "Ana", "ana@exemplo.com", "hash", Papel.DONO);
    }
}
