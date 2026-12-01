package com.alertasaude.dto;

import com.alertasaude.model.Usuario;

import java.util.List;


public record UsuarioResponse(Long id, String nome, String email, List<String> perfis) {

    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(
                u.getId(),
                u.getNome(),
                u.getEmail(),
                u.getPerfis().stream().map(Enum::name).sorted().toList());
    }
}
