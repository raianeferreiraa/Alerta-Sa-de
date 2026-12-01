package com.alertasaude.dto;

import com.alertasaude.model.Prioridade;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

/**
 * Corpo do pedido para registar uma ocorrência
 */
public record OcorrenciaRequest(

        @NotBlank(message = "A descrição é obrigatória")
        @Size(max = 2000, message = "A descrição deve ter no máximo 2000 caracteres")
        String descricao,

        @NotBlank(message = "O endereço é obrigatório")
        @Size(max = 255, message = "O endereço deve ter no máximo 255 caracteres")
        String endereco,

        @DecimalMin(value = "-90.0", message = "Latitude mínima: -90")
        @DecimalMax(value = "90.0", message = "Latitude máxima: 90")
        Double latitude,

        @DecimalMin(value = "-180.0", message = "Longitude mínima: -180")
        @DecimalMax(value = "180.0", message = "Longitude máxima: 180")
        Double longitude,

        @NotNull(message = "A prioridade é obrigatória (BAIXA, MEDIA, ALTA ou URGENTE)")
        Prioridade prioridade,

        @NotNull(message = "A categoria é obrigatória")
        Long categoriaId,

        /** Ficheiro da foto enviado diretamente pela câmara ou upload (opcional). */
        MultipartFile fotoFile
) {
}