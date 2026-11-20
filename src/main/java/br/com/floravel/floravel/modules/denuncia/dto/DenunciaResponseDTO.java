package br.com.floravel.floravel.modules.denuncia.dto;

import br.com.floravel.floravel.modules.denuncia.model.Denuncia;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DenunciaResponseDTO {

    private String id;
    private String denuncianteUsuarioId;
    private String denuncianteCodigoPublico;
    private String denunciadoUsuarioId;
    private String denunciadoCodigoPublico;
    private String salaId;
    private String motivo;
    private String oQueFez;
    private String oQueSentiu;
    private Boolean bloquearUsuario;
    private String status;
    private LocalDateTime dataDenuncia;
    private String mensagemAcolhimento;
    private Integer pesoSeveridade;
    private Boolean disjuntorSalaAcionado;
    private String acaoDisjuntor;
    private Long incidenciaUltimos7Dias;
    private Long incidenciaUltimos30Dias;

    public static DenunciaResponseDTO fromEntity(Denuncia entity) {
        return DenunciaResponseDTO.builder()
                .id(entity.getId())
                .denuncianteUsuarioId(entity.getDenunciante().getId())
                .denuncianteCodigoPublico(entity.getDenunciante().getCodigoPublico())
                .denunciadoUsuarioId(entity.getDenunciadoUsuarioId())
                .denunciadoCodigoPublico(entity.getDenunciadoCodigoPublico())
                .salaId(entity.getSalaId())
                .motivo(entity.getMotivo())
                .oQueFez(entity.getOQueFez())
                .oQueSentiu(entity.getOQueSentiu())
                .bloquearUsuario(entity.getBloquearUsuario())
                .status(entity.getStatus())
                .dataDenuncia(entity.getDataDenuncia())
                .pesoSeveridade(1)
                .disjuntorSalaAcionado(false)
                .acaoDisjuntor("NENHUMA")
                .incidenciaUltimos7Dias(0L)
                .incidenciaUltimos30Dias(0L)
                .mensagemAcolhimento("Sua denúncia foi registrada com total sigilo e acolhimento. Nossa equipe de moderação e psicologia atuará prontamente.")
                .build();
    }
}
