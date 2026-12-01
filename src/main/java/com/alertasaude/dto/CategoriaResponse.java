package com.alertasaude.dto;

import com.alertasaude.model.Categoria;

/** Categoria devolvida pela API (o cliente precisa do id para registar ocorrências). */
public record CategoriaResponse(Long id, String nome, String descricao) {

    public static CategoriaResponse from(Categoria c) {
        return new CategoriaResponse(c.getId(), c.getNome(), c.getDescricao());
    }
}
