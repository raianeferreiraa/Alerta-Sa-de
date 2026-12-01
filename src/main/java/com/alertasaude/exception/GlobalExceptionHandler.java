package com.alertasaude.exception;

import com.alertasaude.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

/**
 * Tratamento centralizado de exceções para todos os controllers

 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ------------------------------------------------------------------
    // 400 - pedido inválido
    // ------------------------------------------------------------------

    /** Falha nas validações do @Valid no corpo do pedido  */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> tratarValidacao(MethodArgumentNotValidException ex,
                                                    HttpServletRequest request) {
        List<ApiError.CampoInvalido> campos = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> new ApiError.CampoInvalido(erro.getField(), erro.getDefaultMessage()))
                .toList();
        return resposta(HttpStatus.BAD_REQUEST,
                "Dados inválidos. Verifique os campos informados.", request, campos);
    }

    /** JSON malformado ou valor de enum inválido no corpo ( */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> tratarCorpoIlegivel(HttpMessageNotReadableException ex,
                                                        HttpServletRequest request) {
        return resposta(HttpStatus.BAD_REQUEST,
                "Corpo do pedido ilegível ou com formato/valores inválidos.", request, null);
    }

    /** Parâmetro de URL com tipo errado */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> tratarTipoInvalido(MethodArgumentTypeMismatchException ex,
                                                       HttpServletRequest request) {
        return resposta(HttpStatus.BAD_REQUEST,
                "Valor inválido para o parâmetro '" + ex.getName() + "'.", request, null);
    }

    // ------------------------------------------------------------------
    // 401 / 403 - segurança
    // ------------------------------------------------------------------

    /** Perfil sem permissão  */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> tratarAcessoNegado(AccessDeniedException ex,
                                                       HttpServletRequest request) {
        return resposta(HttpStatus.FORBIDDEN,
                "Acesso negado: o seu perfil não tem permissão para esta operação.", request, null);
    }

    /** Falha de autenticação lançada dentro de um controller/service. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> tratarAutenticacao(AuthenticationException ex,
                                                       HttpServletRequest request) {
        return resposta(HttpStatus.UNAUTHORIZED,
                "Autenticação necessária ou credenciais inválidas.", request, null);
    }

    // ------------------------------------------------------------------
    // 404 / 409 - regras de negócio e conflitos
    // ------------------------------------------------------------------

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ApiError> tratarNaoEncontrado(RecursoNaoEncontradoException ex,
                                                        HttpServletRequest request) {
        return resposta(HttpStatus.NOT_FOUND, ex.getMessage(), request, null);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ApiError> tratarRegraNegocio(RegraNegocioException ex,
                                                       HttpServletRequest request) {
        return resposta(HttpStatus.CONFLICT, ex.getMessage(), request, null);
    }

    /** Violação de constraint do banco (ex.: e-mail duplicado). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> tratarIntegridade(DataIntegrityViolationException ex,
                                                      HttpServletRequest request) {
        log.warn("Violação de integridade em {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return resposta(HttpStatus.CONFLICT,
                "A operação viola uma restrição de integridade dos dados.", request, null);
    }

    /** Dois utilizadores alteraram o mesmo registo ao mesmo tempo (@Version). */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> tratarConcorrencia(ObjectOptimisticLockingFailureException ex,
                                                       HttpServletRequest request) {
        return resposta(HttpStatus.CONFLICT,
                "O registo foi alterado por outro utilizador. Atualize e tente novamente.", request, null);
    }

   
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> tratarGenerico(Exception ex, HttpServletRequest request) {
        if (ex instanceof ErrorResponse erroSpring) {
            HttpStatus status = HttpStatus.resolve(erroSpring.getStatusCode().value());
            if (status != null) {
                String detalhe = erroSpring.getBody().getDetail();
                return resposta(status,
                        detalhe != null ? detalhe : status.getReasonPhrase(), request, null);
            }
        }
        log.error("Erro inesperado em {}", request.getRequestURI(), ex);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro interno. Tente novamente mais tarde.", request, null);
    }

    // ------------------------------------------------------------------

    private ResponseEntity<ApiError> resposta(HttpStatus status, String mensagem,
                                              HttpServletRequest request,
                                              List<ApiError.CampoInvalido> campos) {
        ApiError corpo = ApiError.of(status, mensagem, request.getRequestURI(), campos);
        return ResponseEntity.status(status).body(corpo);
    }
}
