package com.alertasaude.controller;

import com.alertasaude.dto.NovoUsuarioRequest;
import com.alertasaude.dto.UsuarioResponse;
import com.alertasaude.model.Perfil;
import com.alertasaude.model.Usuario;
import com.alertasaude.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/acs")
    @PreAuthorize("hasAnyRole('VIGILANCIA', 'ADMIN')")
    public ResponseEntity<UsuarioResponse> cadastrarAcs(@Valid @RequestBody NovoUsuarioRequest req) {
        String emailNormalizado = req.email().trim().toLowerCase();

        if (usuarioRepository.findByEmail(emailNormalizado).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um usuário com este e-mail.");
        }

        Usuario novoAcs = new Usuario(
                req.nome().trim(),
                emailNormalizado,
                passwordEncoder.encode(req.senha()),
                Set.of(Perfil.ROLE_ACS)
        );

        Usuario salvo = usuarioRepository.save(novoAcs);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(UsuarioResponse.from(salvo));
    }
}