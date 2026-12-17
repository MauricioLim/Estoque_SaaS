package com.saas.validade.usuario;

import com.saas.validade.compartilhado.erro.ConflitoException;
import com.saas.validade.compartilhado.erro.NaoEncontradoException;
import com.saas.validade.compartilhado.seguranca.TenantContext;
import com.saas.validade.empresa.Empresa;
import com.saas.validade.empresa.EmpresaRepository;
import com.saas.validade.usuario.dto.NovoUsuarioRequest;
import com.saas.validade.usuario.dto.UsuarioResponse;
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
class UsuarioServiceTest {

    private static final Long EMPRESA = 10L;

    @Mock UsuarioRepository usuarios;
    @Mock EmpresaRepository empresas;
    @Mock PasswordEncoder passwordEncoder;
    @Mock TenantContext tenant;
    @InjectMocks UsuarioService service;

    @Test
    void criarGeraFuncionarioNaEmpresaDoTokenComEmailNormalizadoESenhaCriptografada() {
        Empresa empresaDoToken = new Empresa("Mercadinho");
        when(tenant.empresaId()).thenReturn(EMPRESA);
        when(empresas.getReferenceById(EMPRESA)).thenReturn(empresaDoToken);
        when(usuarios.existsByEmail("ana@exemplo.com")).thenReturn(false);
        when(passwordEncoder.encode("senha-123")).thenReturn("hash");
        when(usuarios.save(any())).thenAnswer(i -> i.getArgument(0));

        UsuarioResponse resposta = service.criar(new NovoUsuarioRequest(" Ana ", " Ana@Exemplo.com ", "senha-123"));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        Usuario salvo = captor.getValue();
        assertThat(salvo.getEmail()).isEqualTo("ana@exemplo.com");
        assertThat(salvo.getNome()).isEqualTo("Ana");
        assertThat(salvo.getSenhaHash()).isEqualTo("hash");
        assertThat(salvo.getPapel()).isEqualTo(Papel.FUNCIONARIO);
        assertThat(salvo.isAtivo()).isTrue();
        assertThat(salvo.getEmpresa()).isSameAs(empresaDoToken);
        assertThat(resposta.papel()).isEqualTo(Papel.FUNCIONARIO);
        assertThat(resposta.email()).isEqualTo("ana@exemplo.com");
    }

    @Test
    void criarComEmailJaUsadoLancaConflitoSemSalvar() {
        when(usuarios.existsByEmail("ana@exemplo.com")).thenReturn(true);

        assertThatThrownBy(() -> service.criar(new NovoUsuarioRequest("Ana", " ANA@exemplo.com", "senha-123")))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("E-mail já cadastrado");
        verify(usuarios, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void desativarDonoLancaConflitoEDonoContinuaAtivo() {
        Usuario dono = usuario(Papel.DONO);
        when(tenant.empresaId()).thenReturn(EMPRESA);
        when(usuarios.findByIdAndEmpresaId(1L, EMPRESA)).thenReturn(Optional.of(dono));

        assertThatThrownBy(() -> service.desativar(1L))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("O dono da empresa não pode ser desativado");
        assertThat(dono.isAtivo()).isTrue();
    }

    @Test
    void desativarFuncionarioAtivoDesativaSemSaveExplicito() {
        Usuario funcionario = usuario(Papel.FUNCIONARIO);
        when(tenant.empresaId()).thenReturn(EMPRESA);
        when(usuarios.findByIdAndEmpresaId(2L, EMPRESA)).thenReturn(Optional.of(funcionario));

        UsuarioResponse resposta = service.desativar(2L);

        assertThat(resposta.ativo()).isFalse();
        assertThat(funcionario.isAtivo()).isFalse();
        verify(usuarios, never()).save(any());
    }

    @Test
    void desativarQuemJaEstaInativoEIdempotente() {
        Usuario funcionario = usuario(Papel.FUNCIONARIO);
        funcionario.desativar();
        when(tenant.empresaId()).thenReturn(EMPRESA);
        when(usuarios.findByIdAndEmpresaId(2L, EMPRESA)).thenReturn(Optional.of(funcionario));

        assertThat(service.desativar(2L).ativo()).isFalse();
        assertThat(service.desativar(2L).ativo()).isFalse();
        assertThat(funcionario.isAtivo()).isFalse();
    }

    @Test
    void reativarFuncionarioInativoReativa() {
        Usuario funcionario = usuario(Papel.FUNCIONARIO);
        funcionario.desativar();
        when(tenant.empresaId()).thenReturn(EMPRESA);
        when(usuarios.findByIdAndEmpresaId(2L, EMPRESA)).thenReturn(Optional.of(funcionario));

        assertThat(service.reativar(2L).ativo()).isTrue();
        assertThat(funcionario.isAtivo()).isTrue();
    }

    @Test
    void reativarQuemJaEstaAtivoEIdempotente() {
        Usuario funcionario = usuario(Papel.FUNCIONARIO);
        when(tenant.empresaId()).thenReturn(EMPRESA);
        when(usuarios.findByIdAndEmpresaId(2L, EMPRESA)).thenReturn(Optional.of(funcionario));

        assertThat(service.reativar(2L).ativo()).isTrue();
        assertThat(service.reativar(2L).ativo()).isTrue();
        assertThat(funcionario.isAtivo()).isTrue();
    }

    @Test
    void desativarEReativarUsuarioForaDaEmpresaLancaNaoEncontrado() {
        when(tenant.empresaId()).thenReturn(EMPRESA);
        when(usuarios.findByIdAndEmpresaId(99L, EMPRESA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.desativar(99L))
                .isInstanceOf(NaoEncontradoException.class)
                .hasMessage("Usuário não encontrado");
        assertThatThrownBy(() -> service.reativar(99L))
                .isInstanceOf(NaoEncontradoException.class)
                .hasMessage("Usuário não encontrado");
    }

    private static Usuario usuario(Papel papel) {
        return new Usuario(new Empresa("Mercadinho"), "Fulano", "fulano@exemplo.com", "hash", papel);
    }

    @Test
    void normalizarEmailTiraEspacosEColocaEmMinusculas() {
        assertThat(Usuario.normalizarEmail("  Ana@X.COM ")).isEqualTo("ana@x.com");
    }
}
