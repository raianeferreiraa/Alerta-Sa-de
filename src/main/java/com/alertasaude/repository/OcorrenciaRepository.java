package com.alertasaude.repository;

import com.alertasaude.model.Ocorrencia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Acesso a dados de ocorrências.
 
 */
public interface OcorrenciaRepository
        extends JpaRepository<Ocorrencia, Long>, JpaSpecificationExecutor<Ocorrencia> {

    
    Page<Ocorrencia> findByRegistradoPorId(Long usuarioId, Pageable pageable);
}
