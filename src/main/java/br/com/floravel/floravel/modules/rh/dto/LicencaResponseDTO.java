package br.com.floravel.floravel.modules.rh.dto;

import br.com.floravel.floravel.modules.rh.model.LicencaColaboradora;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LicencaResponseDTO {

    private String id;
    private String empresaId;
    private String nomeColaboradora;
    private String emailCorporativo;
    private String departamento;
    private String status;
    private String tokenConvite;
    private LocalDateTime dataConvite;
    private LocalDateTime dataAtivacao;
    private String garantiaSigiloLgpd;

    public static LicencaResponseDTO fromEntity(LicencaColaboradora entity) {
        return LicencaResponseDTO.builder()
                .id(entity.getId())
                .empresaId(entity.getEmpresaId())
                .nomeColaboradora(entity.getNomeColaboradora())
                .emailCorporativo(entity.getEmailCorporativo())
                .departamento(entity.getDepartamento())
                .status(entity.getStatus())
                .tokenConvite(entity.getTokenConvite())
                .dataConvite(entity.getDataConvite())
                .dataAtivacao(entity.getDataAtivacao())
                .garantiaSigiloLgpd("Muralha de Fogo Ativa: O RH visualiza apenas o status da licença, sem acesso a triagens, rodas ou agendas individuais.")
                .build();
    }
}
