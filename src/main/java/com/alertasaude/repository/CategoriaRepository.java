package com.alertasaude.repository;

import com.alertasaude.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso a dados de categorias. */
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
}
