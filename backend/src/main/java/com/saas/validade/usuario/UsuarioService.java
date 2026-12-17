package com.saas.validade.usuario;

import com.saas.validade.compartilhado.erro.NaoEncontradoException;
import com.saas.validade.compartilhado.seguranca.TenantContext;
import com.saas.validade.usuario.dto.UsuarioResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final TenantContext tenant;

    public UsuarioService(UsuarioRepository usuarios, TenantContext tenant) {
        this.usuarios = usuarios;
        this.tenant = tenant;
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
