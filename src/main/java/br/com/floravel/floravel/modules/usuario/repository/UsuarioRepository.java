package br.com.floravel.floravel.modules.usuario.repository;

import br.com.floravel.floravel.modules.usuario.model.Usuario;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, String> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<Usuario> findByCodigoPublico(String codigoPublico);

    boolean existsByCodigoPublico(String codigoPublico);
}
