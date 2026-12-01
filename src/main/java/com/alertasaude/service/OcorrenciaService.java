package com.alertasaude.service;

import com.alertasaude.dto.OcorrenciaRequest;
import com.alertasaude.dto.OcorrenciaResponse;
import com.alertasaude.dto.PaginaResponse;
import com.alertasaude.exception.RecursoNaoEncontradoException;
import com.alertasaude.exception.RegraNegocioException;
import com.alertasaude.model.Categoria;
import com.alertasaude.model.Foto;
import com.alertasaude.model.Ocorrencia;
import com.alertasaude.model.Prioridade;
import com.alertasaude.model.StatusOcorrencia;
import com.alertasaude.model.Usuario;
import com.alertasaude.repository.CategoriaRepository;
import com.alertasaude.repository.OcorrenciaRepository;
import com.alertasaude.repository.UsuarioRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Regras de negócio das ocorrências.
 
 */
@Service
public class OcorrenciaService {

    private final OcorrenciaRepository ocorrenciaRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;

    public OcorrenciaService(OcorrenciaRepository ocorrenciaRepository,
                             CategoriaRepository categoriaRepository,
                             UsuarioRepository usuarioRepository) {
        this.ocorrenciaRepository = ocorrenciaRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    
    @Transactional
    public OcorrenciaResponse registrar(OcorrenciaRequest request, Long autorId) {
        Categoria categoria = categoriaRepository.findById(request.categoriaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Categoria " + request.categoriaId() + " não encontrada"));

        Usuario autor = usuarioRepository.getReferenceById(autorId);

        Ocorrencia ocorrencia = new Ocorrencia(
                request.descricao(),
                request.endereco(),
                request.latitude(),
                request.longitude(),
                request.prioridade(),
                categoria,
                autor);

        salvarFotoSeInformada(request, ocorrencia);

        
        return OcorrenciaResponse.from(ocorrenciaRepository.save(ocorrencia));
    }

   
    @Transactional
    public OcorrenciaResponse atualizar(Long ocorrenciaId, OcorrenciaRequest request, Long autorId) {
        Ocorrencia ocorrencia = ocorrenciaRepository.findById(ocorrenciaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ocorrência " + ocorrenciaId + " não encontrada"));

        validarPropriedadeEPendente(ocorrencia, autorId, "editar");

        Categoria categoria = categoriaRepository.findById(request.categoriaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Categoria " + request.categoriaId() + " não encontrada"));

        ocorrencia.atualizarDados(
                request.descricao(),
                request.endereco(),
                request.latitude(),
                request.longitude(),
                request.prioridade(),
                categoria);

        salvarFotoSeInformada(request, ocorrencia);

        return OcorrenciaResponse.from(ocorrencia);
    }

    
    @Transactional
    public void excluir(Long ocorrenciaId, Long autorId) {
        Ocorrencia ocorrencia = ocorrenciaRepository.findById(ocorrenciaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ocorrência " + ocorrenciaId + " não encontrada"));

        validarPropriedadeEPendente(ocorrencia, autorId, "excluir");

        ocorrenciaRepository.delete(ocorrencia);
    }

  
    @Transactional(readOnly = true)
    public PaginaResponse<OcorrenciaResponse> listar(StatusOcorrencia status,
                                                     Prioridade prioridade,
                                                     Pageable pageable) {
        Specification<Ocorrencia> filtro = filtrar(status, prioridade);
        return PaginaResponse.de(
                ocorrenciaRepository.findAll(filtro, pageable).map(OcorrenciaResponse::from));
    }

   
    @Transactional(readOnly = true)
    public PaginaResponse<OcorrenciaResponse> listarDoUsuario(Long usuarioId, Pageable pageable) {
        return PaginaResponse.de(
                ocorrenciaRepository.findByRegistradoPorId(usuarioId, pageable)
                        .map(OcorrenciaResponse::from));
    }

   
    @Transactional
    public OcorrenciaResponse resolver(Long ocorrenciaId, Long responsavelId) {
        Ocorrencia ocorrencia = ocorrenciaRepository.findById(ocorrenciaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Ocorrência " + ocorrenciaId + " não encontrada"));

        if (ocorrencia.getStatus() == StatusOcorrencia.RESOLVIDO) {
            throw new RegraNegocioException("A ocorrência " + ocorrenciaId + " já está resolvida");
        }

        ocorrencia.marcarComoResolvida(usuarioRepository.getReferenceById(responsavelId));
        return OcorrenciaResponse.from(ocorrencia);
    }

    private void validarPropriedadeEPendente(Ocorrencia ocorrencia, Long usuarioId, String acao) {
        if (ocorrencia.getRegistradoPor() == null || !ocorrencia.getRegistradoPor().getId().equals(usuarioId)) {
            throw new RegraNegocioException("Só o ACS que registou a ocorrência pode " + acao + ".");
        }
        if (ocorrencia.getStatus() != StatusOcorrencia.PENDENTE) {
            throw new RegraNegocioException("Apenas ocorrências PENDENTES podem ser " + acao + "das.");
        }
    }

    private void salvarFotoSeInformada(OcorrenciaRequest request, Ocorrencia ocorrencia) {
        if (request.fotoFile() != null && !request.fotoFile().isEmpty()) {
            try {
                Path diretorioUploads = Paths.get("uploads");
                if (!Files.exists(diretorioUploads)) {
                    Files.createDirectories(diretorioUploads);
                }

                String nomeOriginal = request.fotoFile().getOriginalFilename();
                String nomeUnico = UUID.randomUUID().toString() + "_" + (nomeOriginal != null ? nomeOriginal : "foto.jpg");
                Path caminhoDestino = diretorioUploads.resolve(nomeUnico);

                request.fotoFile().transferTo(caminhoDestino.toFile());
                ocorrencia.adicionarFoto(new Foto("/uploads/" + nomeUnico));
            } catch (Exception e) {
                throw new RegraNegocioException("Erro ao guardar o ficheiro da foto: " + e.getMessage());
            }
        }
    }

  
    private Specification<Ocorrencia> filtrar(StatusOcorrencia status, Prioridade prioridade) {
        return (root, query, cb) -> {
            List<Predicate> condicoes = new ArrayList<>();
            if (status != null) {
                condicoes.add(cb.equal(root.get("status"), status));
            }
            if (prioridade != null) {
                condicoes.add(cb.equal(root.get("prioridade"), prioridade));
            }
            return cb.and(condicoes.toArray(new Predicate[0]));
        };
    }
}