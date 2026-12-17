package com.saas.validade.auth;

import com.saas.validade.auth.dto.LoginRequest;
import com.saas.validade.compartilhado.erro.CredenciaisInvalidasException;
import com.saas.validade.empresa.EmpresaRepository;
import com.saas.validade.usuario.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** B4 e B5: entradas impossíveis no login viram 401 genérico antes de ir ao banco ou ao BCrypt. */
@ExtendWith(MockitoExtension.class)
class AuthServiceLoginBordasTest {

    @Mock EmpresaRepository empresas;
    @Mock UsuarioRepository usuarios;
    @Mock PasswordEncoder passwordEncoder;
    @Mock TokenService tokens;
    @InjectMocks AuthService service;

    @Test
    void emailComCaractereNuloDa401SemConsultarOBanco() {
        assertThatThrownBy(() -> service.login(new LoginRequest("ana\u0000@exemplo.com", "senha-segura-123")))
                .isInstanceOf(CredenciaisInvalidasException.class);
        verify(usuarios, never()).findByEmail(anyString());
    }

    @Test
    void senhaAcimaDe72BytesDa401SemConsultarOBanco() {
        assertThatThrownBy(() -> service.login(new LoginRequest("ana@exemplo.com", "\u00e7".repeat(37))))
                .isInstanceOf(CredenciaisInvalidasException.class);
        verify(usuarios, never()).findByEmail(anyString());
        verify(passwordEncoder, never()).matches(any(), any());
    }
}
