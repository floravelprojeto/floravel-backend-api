package br.com.floravel.floravel.domain.mae;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ResponsavelLegalRepository extends JpaRepository<ResponsavelLegal, String> {
    Optional<ResponsavelLegal> findByMaeId(String maeId);
    boolean existsByMaeId(String maeId);
}
