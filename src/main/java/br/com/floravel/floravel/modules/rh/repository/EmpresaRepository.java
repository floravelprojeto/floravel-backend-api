package br.com.floravel.floravel.modules.rh.repository;

import br.com.floravel.floravel.modules.rh.model.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmpresaRepository extends JpaRepository<Empresa, String> {
    Optional<Empresa> findByCnpj(String cnpj);
    boolean existsByCnpjAndIdNot(String cnpj, String id);
}
