package com.alertasaude.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 
 * <pre>
 * {
 *   "timestamp": "2026-11-10T17:30:00",
 *   "status": 400,
 *   "erro": "Bad Request",
 *   "mensagem": "Dados inválidos. Verifique os campos informados.",
 *   "caminho": "/api/ocorrencias",
 *   "campos": [ { "campo": "descricao", "mensagem": "A descrição é obrigatória" } ]
 * }
 * </pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String erro,
        String mensagem,
        String caminho,
        List<CampoInvalido> campos
) {

    /** Detalhe de um campo inválido */
    public record CampoInvalido(String campo, String mensagem) {
    }

    public static ApiError of(HttpStatus status, String mensagem, String caminho) {
        return new ApiError(LocalDateTime.now(), status.value(), status.getReasonPhrase(),
                mensagem, caminho, null);
    }

    public static ApiError of(HttpStatus status, String mensagem, String caminho,
                              List<CampoInvalido> campos) {
        return new ApiError(LocalDateTime.now(), status.value(), status.getReasonPhrase(),
                mensagem, caminho, campos);
    }
}
