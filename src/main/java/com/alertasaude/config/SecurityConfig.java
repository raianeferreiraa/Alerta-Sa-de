package com.alertasaude.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;


@Configuration
@EnableWebSecurity
@EnableMethodSecurity // habilita @PreAuthorize / @PostAuthorize
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   RestSecurityHandlers handlers) throws Exception {
        http
                
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(sessao ->
                        sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth
                        // Arquivos do front-end (src/main/resources/static) são públicos:
                        // a tela de login precisa ser carregada antes de qualquer autenticação.
                        // Os dados continuam protegidos, pois só a API (/api/**) os fornece.
                        .requestMatchers(HttpMethod.GET,
                                "/", "/index.html", "/favicon.ico", "/css/**", "/js/**", "/uploads/**","/manifest.json", "/sw.js", "/icons/**").permitAll()

                        // ACS regista, consulta, edita e exclui as suas próprias ocorrências pendentes
                        .requestMatchers(HttpMethod.POST, "/api/ocorrencias").hasRole("ACS")
                        .requestMatchers(HttpMethod.GET, "/api/ocorrencias/minhas").hasRole("ACS")
                        .requestMatchers(HttpMethod.PUT, "/api/ocorrencias/*").hasRole("ACS")
                        .requestMatchers(HttpMethod.DELETE, "/api/ocorrencias/*").hasRole("ACS")

                        // Vigilância (e Admin) listam todas as ocorrências
                        .requestMatchers(HttpMethod.GET, "/api/ocorrencias")
                        .hasAnyRole("VIGILANCIA", "ADMIN")

                        // Só a Vigilância resolve ocorrências
                        .requestMatchers(HttpMethod.PATCH, "/api/ocorrencias/*/resolver")
                        .hasRole("VIGILANCIA")

                        // Cadastro de novos ACS pela Vigilância ou Admin
                        .requestMatchers(HttpMethod.POST, "/api/usuarios/acs")
                        .hasAnyRole("VIGILANCIA", "ADMIN")

                        // Qualquer outro endpoint (ex.: /api/categorias) exige login
                        .anyRequest().authenticated())

                .httpBasic(basic -> basic.authenticationEntryPoint(handlers))

                // 401 e 403 em JSON, no mesmo formato do GlobalExceptionHandler
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(handlers)
                        .accessDeniedHandler(handlers));

        return http.build();
    }

    /** BCrypt: algoritmo de hash adaptativo e com salt, recomendado para senhas. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}