package br.com.floravel.floravel.modules.mae.repository;

import br.com.floravel.floravel.modules.mae.model.ResgateFlor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResgateFlorRepository extends JpaRepository<ResgateFlor, String> {
    List<ResgateFlor> findByMaeIdOrderByDataResgateDesc(String maeId);
}
