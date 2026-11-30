package br.com.floravel.floravel.modules.rh.repository;

import br.com.floravel.floravel.modules.rh.model.CartaRh;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CartaRhRepository extends JpaRepository<CartaRh, String> {
    List<CartaRh> findByEmpresaIdOrderByDataEnvioDesc(String empresaId);
    List<CartaRh> findByMaeIdOrderByDataEnvioDesc(String maeId);
}
