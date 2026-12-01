package com.alertasaude.config;

import com.alertasaude.model.Categoria;
import com.alertasaude.model.Perfil;
import com.alertasaude.model.Usuario;
import com.alertasaude.repository.CategoriaRepository;
import com.alertasaude.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Carrega dados de exemplo ao iniciar a aplicação.
 *

 *
 * <pre>
 *  acs@alertasaude.com        / acs123        (ROLE_ACS)
 *  vigilancia@alertasaude.com / vigilancia123 (ROLE_VIGILANCIA)
 *  admin@alertasaude.com      / admin123      (ROLE_ADMIN)
 * </pre>
 */
@Component
@Profile("dev")
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UsuarioRepository usuarioRepository,
                           CategoriaRepository categoriaRepository,
                           PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() == 0) {
            usuarioRepository.saveAll(List.of(
                    novoUsuario("Agente Comunitário", "acs@alertasaude.com", "acs123", Perfil.ROLE_ACS),
                    novoUsuario("Fiscal da Vigilância", "vigilancia@alertasaude.com", "vigilancia123", Perfil.ROLE_VIGILANCIA),
                    novoUsuario("Administrador", "admin@alertasaude.com", "admin123", Perfil.ROLE_ADMIN)
            ));
        }

        if (categoriaRepository.count() == 0) {
            categoriaRepository.saveAll(List.of(
                    new Categoria("Foco de dengue", "Água parada e possíveis criadouros do Aedes aegypti"),
                    new Categoria("Esgoto a céu aberto", "Vazamento ou esgoto exposto"),
                    new Categoria("Lixo acumulado", "Descarte irregular de resíduos"),
                    new Categoria("Água contaminada", "Suspeita de contaminação da água de consumo"),
                    new Categoria("Animal peçonhento", "Presença de escorpiões, cobras, aranhas, etc.")
            ));
        }
    }

    private Usuario novoUsuario(String nome, String email, String senha, Perfil perfil) {
        // A senha é guardada sempre como hash BCrypt.
        return new Usuario(nome, email, passwordEncoder.encode(senha), Set.of(perfil));
    }
}
