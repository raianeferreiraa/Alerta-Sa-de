package com.alertasaude.dto;

import com.alertasaude.model.Foto;
import com.alertasaude.model.Ocorrencia;
import com.alertasaude.model.Prioridade;
import com.alertasaude.model.StatusOcorrencia;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Representação de uma ocorrência devolvida pela API.

 */
public record OcorrenciaResponse(
        Long id,
        LocalDateTime dataRegistro,
        String descricao,
        String endereco,
        Double latitude,
        Double longitude,
        StatusOcorrencia status,
        Prioridade prioridade,
        String categoria,
        String registradoPor,
        String resolvidoPor,
        LocalDateTime dataResolucao,
        List<String> fotos
) {

    /**
     * Converte a entidade em DTO. Deve ser chamado dentro de uma transação,
     * pois acede a relações LAZY (categoria, utilizadores e fotos).
     */
    public static OcorrenciaResponse from(Ocorrencia o) {
        return new OcorrenciaResponse(
                o.getId(),
                o.getDataRegistro(),
                o.getDescricao(),
                o.getEndereco(),
                o.getLatitude(),
                o.getLongitude(),
                o.getStatus(),
                o.getPrioridade(),
                o.getCategoria().getNome(),
                o.getRegistradoPor().getNome(),
                o.getResolvidoPor() != null ? o.getResolvidoPor().getNome() : null,
                o.getDataResolucao(),
                o.getFotos().stream().map(Foto::getUrl).toList()
        );
    }
}
