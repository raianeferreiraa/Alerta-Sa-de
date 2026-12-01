package com.alertasaude.controller;

import com.alertasaude.dto.UsuarioResponse;
import com.alertasaude.model.Usuario;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Devolve quem está autenticado.
 */
@RestController
@RequestMapping("/api/me")
public class MeController {

    @GetMapping
    public UsuarioResponse me(@AuthenticationPrincipal Usuario usuario) {
        return UsuarioResponse.from(usuario);
    }
}
