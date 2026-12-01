package com.alertasaude.config;

import com.alertasaude.dto.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Respostas JSON para erros de segurança ocorridos <b>nos filtros</b> do Spring Security.
 *
 * 
 * <ul>
 *   <li>401 - sem credenciais ou credenciais inválidas ({@link AuthenticationEntryPoint});</li>
 *   <li>403 - autenticado mas sem o perfil necessário ({@link AccessDeniedHandler}).</li>
 * </ul>
 */
@Component
public class RestSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public RestSecurityHandlers(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        
        if (!"XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            response.setHeader("WWW-Authenticate", "Basic realm=\"AlertaSaude\"");
        }
        escrever(response, ApiError.of(HttpStatus.UNAUTHORIZED,
                "Autenticação necessária ou credenciais inválidas.", request.getRequestURI()));
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        escrever(response, ApiError.of(HttpStatus.FORBIDDEN,
                "Acesso negado: o seu perfil não tem permissão para esta operação.",
                request.getRequestURI()));
    }

    private void escrever(HttpServletResponse response, ApiError erro) throws IOException {
        response.setStatus(erro.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), erro);
    }
}
