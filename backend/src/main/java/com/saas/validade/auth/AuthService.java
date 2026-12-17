package com.saas.validade.auth;

import com.saas.validade.auth.dto.CadastroRequest;
import com.saas.validade.auth.dto.LoginRequest;
import com.saas.validade.auth.dto.TokenResponse;
import com.saas.validade.compartilhado.Texto;
import com.saas.validade.compartilhado.erro.ConflitoException;
import com.saas.validade.compartilhado.erro.CredenciaisInvalidasException;
import com.saas.validade.compartilhado.validacao.SenhaBcryptValidator;
import com.saas.validade.empresa.Empresa;
import com.saas.validade.empresa.EmpresaRepository;
import com.saas.validade.usuario.Papel;
import com.saas.validade.usuario.Usuario;
import com.saas.validade.usuario.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final EmpresaRepository empresas;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;

    public AuthService(EmpresaRepository empresas, UsuarioRepository usuarios,
                       PasswordEncoder passwordEncoder, TokenService tokens) {
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    /** Cria a empresa e o usuário dono, já devolvendo o token de acesso. */
    @Transactional
    public TokenResponse cadastrar(CadastroRequest req) {
        String email = Usuario.normalizarEmail(req.email());
        if (usuarios.existsByEmail(email)) {
            throw new ConflitoException("E-mail já cadastrado");
        }
        Empresa empresa = empresas.save(new Empresa(Texto.aparar(req.nomeEmpresa())));
        Usuario dono = usuarios.save(new Usuario(empresa, Texto.aparar(req.nome()), email,
                passwordEncoder.encode(req.senha()), Papel.DONO));
        return tokens.gerar(dono);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest req) {
        // Mesma resposta para e-mail inexistente, senha errada ou usuário inativo:
        // não revela quais e-mails existem na base.
        String email = Usuario.normalizarEmail(req.email());
        // Recusa antes do banco, com o mesmo 401: U+0000 faria o Postgres falhar (B4) e senha acima
        // de 72 bytes seria truncada pelo BCrypt (B5). A resposta não depende de o e-mail existir.
        if (Texto.temControle(email) || !SenhaBcryptValidator.cabeNoBcrypt(req.senha())) {
            throw new CredenciaisInvalidasException();
        }
        Usuario usuario = usuarios.findByEmail(email)
                .filter(Usuario::isAtivo)
                .filter(u -> passwordEncoder.matches(req.senha(), u.getSenhaHash()))
                .orElseThrow(CredenciaisInvalidasException::new);
        return tokens.gerar(usuario);
    }
}
