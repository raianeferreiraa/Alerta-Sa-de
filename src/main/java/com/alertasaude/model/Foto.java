package com.alertasaude.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Foto anexada a uma ocorrência.

 */
@Entity
@Table(name = "fotos")
public class Foto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dataUpload;

    /** Lado "dono" da relação: a FK ocorrencia_id fica nesta tabela. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ocorrencia_id", nullable = false)
    private Ocorrencia ocorrencia;

    protected Foto() {
        // exigido pelo JPA
    }

    public Foto(String url) {
        this.url = url;
    }

    @PrePersist
    void aoPersistir() {
        this.dataUpload = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public LocalDateTime getDataUpload() {
        return dataUpload;
    }

    public Ocorrencia getOcorrencia() {
        return ocorrencia;
    }

    /** Usado por {@link Ocorrencia#adicionarFoto(Foto)} para manter os dois lados sincronizados. */
    void setOcorrencia(Ocorrencia ocorrencia) {
        this.ocorrencia = ocorrencia;
    }
}
