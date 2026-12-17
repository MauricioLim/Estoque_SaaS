package com.saas.validade.usuario;

import com.saas.validade.usuario.dto.MeResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dados de quem está logado. Aberto a qualquer autenticado (cai no anyRequest().authenticated()). */
@RestController
public class MeController {

    private final UsuarioService service;

    public MeController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping("/api/me")
    public MeResponse me() {
        return service.me();
    }
}
