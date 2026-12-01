package com.alertasaude.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Ocorrência de saúde pública registada por um ACS e tratada pela Vigilância Sanitária.
 */
@Entity
@Table(name = "ocorrencias", indexes = {
        @Index(name = "idx_ocorrencia_status", columnList = "status"),
        @Index(name = "idx_ocorrencia_prioridade", columnList = "prioridade")
})
public class Ocorrencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

   
    @Column(nullable = false, updatable = false)
    private LocalDateTime dataRegistro;

    @Column(nullable = false, length = 2000)
    private String descricao;

    @Column(nullable = false, length = 255)
    private String endereco;

    /** Coordenadas opcionais */
    private Double latitude;

    private Double longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusOcorrencia status = StatusOcorrencia.PENDENTE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Prioridade prioridade;

    /** Data em que a Vigilância marcou a ocorrência como resolvida. */
    private LocalDateTime dataResolucao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    /** ACS que registou a ocorrência. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por_id", nullable = false)
    private Usuario registradoPor;

    /** Utilizador da Vigilância que resolveu a ocorência  */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolvido_por_id")
    private Usuario resolvidoPor;

    
    @OneToMany(mappedBy = "ocorrencia", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Foto> fotos = new ArrayList<>();

   
    @Version
    private Long versao;

    protected Ocorrencia() {
        // exigido pelo JPA
    }

    public Ocorrencia(String descricao, String endereco, Double latitude, Double longitude,
                      Prioridade prioridade, Categoria categoria, Usuario registradoPor) {
        this.descricao = descricao;
        this.endereco = endereco;
        this.latitude = latitude;
        this.longitude = longitude;
        this.prioridade = prioridade;
        this.categoria = categoria;
        this.registradoPor = registradoPor;
    }

    /** Callback do JPA executado antes do INSERT. */
    @PrePersist
    void aoPersistir() {
        this.dataRegistro = LocalDateTime.now();
        if (this.status == null) {
            this.status = StatusOcorrencia.PENDENTE;
        }
    }

    /** Associa uma foto mantendo os dois lados da relação consistentes*/
    public void adicionarFoto(Foto foto) {
        foto.setOcorrencia(this);
        this.fotos.add(foto);
    }

    /** Marca a ocorrência como resolvida, registando quem resolveu e quando */
    public void marcarComoResolvida(Usuario responsavel) {
        this.status = StatusOcorrencia.RESOLVIDO;
        this.resolvidoPor = responsavel;
        this.dataResolucao = LocalDateTime.now();
    }
    
    /** Atualiza os dados editáveis de uma ocorrência ainda pendente */
    public void atualizarDados(String descricao, String endereco, Double latitude,
                               Double longitude, Prioridade prioridade, Categoria categoria) {
        this.descricao = descricao;
        this.endereco = endereco;
        this.latitude = latitude;
        this.longitude = longitude;
        this.prioridade = prioridade;
        this.categoria = categoria;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getDataRegistro() {
        return dataRegistro;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getEndereco() {
        return endereco;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public StatusOcorrencia getStatus() {
        return status;
    }

    public Prioridade getPrioridade() {
        return prioridade;
    }

    public LocalDateTime getDataResolucao() {
        return dataResolucao;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public Usuario getRegistradoPor() {
        return registradoPor;
    }

    public Usuario getResolvidoPor() {
        return resolvidoPor;
    }

    public List<Foto> getFotos() {
        return fotos;
    }
}
