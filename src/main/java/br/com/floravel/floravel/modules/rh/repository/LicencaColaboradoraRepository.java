package br.com.floravel.floravel.modules.rh.repository;

import br.com.floravel.floravel.modules.rh.model.LicencaColaboradora;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LicencaColaboradoraRepository extends JpaRepository<LicencaColaboradora, String> {
    List<LicencaColaboradora> findByEmpresaId(String empresaId);
    List<LicencaColaboradora> findByEmpresaIdOrderByDataConviteDesc(String empresaId);
    Optional<LicencaColaboradora> findByTokenConvite(String tokenConvite);
    Optional<LicencaColaboradora> findFirstByMaeIdAndStatusOrderByDataAtivacaoDesc(String maeId, String status);
    boolean existsByEmpresaIdAndEmailCorporativo(String empresaId, String emailCorporativo);
}
