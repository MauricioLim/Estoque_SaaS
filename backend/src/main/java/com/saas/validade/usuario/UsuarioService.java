package com.saas.validade.usuario;

import com.saas.validade.compartilhado.Texto;
import com.saas.validade.compartilhado.erro.ConflitoException;
import com.saas.validade.compartilhado.erro.NaoEncontradoException;
import com.saas.validade.compartilhado.erro.SessaoInvalidaException;
import com.saas.validade.compartilhado.seguranca.TenantContext;
import com.saas.validade.empresa.EmpresaRepository;
import com.saas.validade.usuario.dto.MeResponse;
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
        Usuario usuario = new Usuario(empresas.getReferenceById(tenant.empresaId()), Texto.aparar(req.nome()), email,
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
        return UsuarioResponse.de(buscarDaEmpresa(id));
    }

    /**
     * Ordem: 404 (outra empresa ou inexistente), depois 409 se for DONO (RN7), depois muda o estado.
     * Idempotente (RN8): se já está inativo, só devolve o estado atual. Grava por dirty checking.
     */
    @Transactional
    public UsuarioResponse desativar(Long id) {
        Usuario usuario = buscarDaEmpresa(id);
        if (usuario.getPapel() == Papel.DONO) {
            throw new ConflitoException("O dono da empresa não pode ser desativado");
        }
        if (usuario.isAtivo()) {
            usuario.desativar();
        }
        return UsuarioResponse.de(usuario);
    }

    /** Idempotente (RN8): se já está ativo, só devolve o estado atual. */
    @Transactional
    public UsuarioResponse reativar(Long id) {
        Usuario usuario = buscarDaEmpresa(id);
        if (!usuario.isAtivo()) {
            usuario.reativar();
        }
        return UsuarioResponse.de(usuario);
    }

    /**
     * Consulta o banco a cada chamada: usuário inativo (ou fora da empresa do token) recebe 401,
     * para o front levar ao login (RN12, ADR 0004). A resposta é montada aqui porque a empresa é LAZY.
     */
    @Transactional(readOnly = true)
    public MeResponse me() {
        return usuarios.findByIdAndEmpresaId(tenant.usuarioId(), tenant.empresaId())
                .filter(Usuario::isAtivo)
                .map(MeResponse::de)
                .orElseThrow(SessaoInvalidaException::new);
    }

    private Usuario buscarDaEmpresa(Long id) {
        return usuarios.findByIdAndEmpresaId(id, tenant.empresaId())
                .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
    }
}
