package br.com.floravel.floravel.modules.mae.repository;

import br.com.floravel.floravel.modules.mae.model.Mae;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MaeRepository extends JpaRepository<Mae, String> {

    Optional<Mae> findByUsuarioEmail(String email);

    Optional<Mae> findByUsuarioId(String usuarioId);

    boolean existsByUsuarioEmail(String email);

    boolean existsByCpfHash(String cpfHash);
}
