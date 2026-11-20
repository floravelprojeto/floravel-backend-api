package br.com.floravel.floravel.modules.auth.repository;

import br.com.floravel.floravel.modules.auth.model.TokenRecuperacaoSenha;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TokenRecuperacaoSenhaRepository extends JpaRepository<TokenRecuperacaoSenha, String> {

    Optional<TokenRecuperacaoSenha> findFirstByUsuarioAndUsadoFalseOrderByDataCriacaoDescIdDesc(Usuario usuario);

    Optional<TokenRecuperacaoSenha> findFirstByUsuarioEmailAndUsadoFalseOrderByDataCriacaoDescIdDesc(String email);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TokenRecuperacaoSenha t SET t.usado = true WHERE t.usuario = :usuario AND t.usado = false")
    void invalidarTokensAnteriores(@Param("usuario") Usuario usuario);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE TokenRecuperacaoSenha t SET t.usado = true WHERE t.id = :id AND t.usado = false")
    int consumirTokenAtomicamente(@Param("id") String id);
}
