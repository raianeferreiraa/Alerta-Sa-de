package com.alertasaude.controller;

import com.alertasaude.dto.CategoriaResponse;
import com.alertasaude.service.CategoriaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Lista as categorias disponíveis. Qualquer utilizador autenticado pode consultar,
 * pois o ACS precisa do id da categoria para registar uma ocorrência.
 */
@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public List<CategoriaResponse> listar() {
        return categoriaService.listar();
    }
}
