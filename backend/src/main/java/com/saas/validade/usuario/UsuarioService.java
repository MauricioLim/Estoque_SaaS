package com.saas.validade.usuario;

import com.saas.validade.compartilhado.erro.ConflitoException;
import com.saas.validade.compartilhado.erro.NaoEncontradoException;
import com.saas.validade.compartilhado.seguranca.TenantContext;
import com.saas.validade.empresa.EmpresaRepository;
import com.saas.validade.usuario.dto.NovoUsuarioRequest;
import com.saas.validade.usuario.dto.UsuarioResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final EmpresaRepository empresas;
    private final PasswordEncoder passwordEncoder;
    private final TenantContext tenant;

    public UsuarioService(UsuarioRepository usuarios, EmpresaRepository empresas,
                          PasswordEncoder passwordEncoder, TenantContext tenant) {
        this.usuarios = usuarios;
        this.empresas = empresas;
        this.passwordEncoder = passwordEncoder;
        this.tenant = tenant;
    }

    /** Cria um FUNCIONARIO na empresa de quem está logado. O papel nunca vem da requisição. */
    @Transactional
    public UsuarioResponse criar(NovoUsuarioRequest req) {
        String email = Usuario.normalizarEmail(req.email());
        // Global de propósito: o e-mail é único no sistema todo, em qualquer empresa (RN2).
        if (usuarios.existsByEmail(email)) {
            throw new ConflitoException("E-mail já cadastrado");
        }
        Usuario usuario = new Usuario(empresas.getReferenceById(tenant.empresaId()), req.nome().trim(), email,
                passwordEncoder.encode(req.senha()), Papel.FUNCIONARIO);
        return UsuarioResponse.de(usuarios.save(usuario));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.findAllByEmpresaIdOrderByNome(tenant.empresaId()).stream()
                .map(UsuarioResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscar(Long id) {
        return usuarios.findByIdAndEmpresaId(id, tenant.empresaId())
                .map(UsuarioResponse::de)
                .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
    }
}
