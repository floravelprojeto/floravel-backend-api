package br.com.floravel.floravel.modules.denuncia.repository;

import br.com.floravel.floravel.modules.denuncia.model.Denuncia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DenunciaRepository extends JpaRepository<Denuncia, String> {
    List<Denuncia> findByDenuncianteId(String denuncianteId);
    List<Denuncia> findByStatus(String status);

    @Query("""
        SELECT COUNT(DISTINCT d.denunciante.id)
        FROM Denuncia d
        WHERE d.salaId = :salaId
          AND d.denunciadoUsuarioId = :denunciadoUsuarioId
          AND d.dataDenuncia >= :janelaInicio
    """)
    long contarDenunciantesDistintosNaSalaNoIntervalo(
            @Param("salaId") String salaId,
            @Param("denunciadoUsuarioId") String denunciadoUsuarioId,
            @Param("janelaInicio") LocalDateTime janelaInicio
    );

    @Query("""
        SELECT COUNT(d)
        FROM Denuncia d
        WHERE d.denunciadoUsuarioId = :denunciadoUsuarioId
          AND d.dataDenuncia >= :janelaInicio
    """)
    long contarDenunciasContraUsuarioDesde(
            @Param("denunciadoUsuarioId") String denunciadoUsuarioId,
            @Param("janelaInicio") LocalDateTime janelaInicio
    );

    @Query("""
        SELECT CASE WHEN COUNT(d) > 0 THEN true ELSE false END
        FROM Denuncia d
        WHERE d.bloquearUsuario = true
          AND (
            (d.denunciante.id = :usuarioA AND d.denunciadoUsuarioId = :usuarioB)
            OR
            (d.denunciante.id = :usuarioB AND d.denunciadoUsuarioId = :usuarioA)
          )
    """)
    boolean existeBloqueioCruzadoEntreUsuarios(
            @Param("usuarioA") String usuarioA,
            @Param("usuarioB") String usuarioB
    );
}
