package com.alertasaude.controller;

import com.alertasaude.dto.OcorrenciaRequest;
import com.alertasaude.dto.OcorrenciaResponse;
import com.alertasaude.dto.PaginaResponse;
import com.alertasaude.model.Prioridade;
import com.alertasaude.model.StatusOcorrencia;
import com.alertasaude.model.Usuario;
import com.alertasaude.service.OcorrenciaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints REST de ocorrências.
 */
@RestController
@RequestMapping("/api/ocorrencias")
public class OcorrenciaController {

    private final OcorrenciaService ocorrenciaService;

    public OcorrenciaController(OcorrenciaService ocorrenciaService) {
        this.ocorrenciaService = ocorrenciaService;
    }

    /**
     * Regista uma ocorrência com suporte a upload de ficheiro/foto (FormData). Apenas ACS.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ACS')")
    public ResponseEntity<OcorrenciaResponse> registrar(@Valid @ModelAttribute OcorrenciaRequest request,
                                                        @AuthenticationPrincipal Usuario usuario) {
        OcorrenciaResponse criada = ocorrenciaService.registrar(request, usuario.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    /**
     * Atualiza uma ocorrência PENDENTE registada pelo próprio ACS.
     */
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ACS')")
    public OcorrenciaResponse atualizar(@PathVariable Long id,
                                        @Valid @ModelAttribute OcorrenciaRequest request,
                                        @AuthenticationPrincipal Usuario usuario) {
        return ocorrenciaService.atualizar(id, request, usuario.getId());
    }

    /**
     * Exclui uma ocorrência PENDENTE registada pelo próprio ACS.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ACS')")
    public ResponseEntity<Void> excluir(@PathVariable Long id,
                                        @AuthenticationPrincipal Usuario usuario) {
        ocorrenciaService.excluir(id, usuario.getId());
        return ResponseEntity.noContent().build();
    }

    /**
     * Lista todas as ocorrências. Vigilância e Admin.
  
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('VIGILANCIA', 'ADMIN')")
    public PaginaResponse<OcorrenciaResponse> listar(
            @RequestParam(required = false) StatusOcorrencia status,
            @RequestParam(required = false) Prioridade prioridade,
            @PageableDefault(size = 20, sort = "dataRegistro", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ocorrenciaService.listar(status, prioridade, pageable);
    }

    /** Lista as ocorrências registadas pelo próprio ACS autenticado. */
    @GetMapping("/minhas")
    @PreAuthorize("hasRole('ACS')")
    public PaginaResponse<OcorrenciaResponse> listarMinhas(
            @AuthenticationPrincipal Usuario usuario,
            @PageableDefault(size = 20, sort = "dataRegistro", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ocorrenciaService.listarDoUsuario(usuario.getId(), pageable);
    }

    /**
     * Altera o status para RESOLVIDO. Apenas Vigilância Sanitária.
     */
    @PatchMapping("/{id}/resolver")
    @PreAuthorize("hasRole('VIGILANCIA')")
    public OcorrenciaResponse resolver(@PathVariable Long id,
                                       @AuthenticationPrincipal Usuario usuario) {
        return ocorrenciaService.resolver(id, usuario.getId());
    }
}