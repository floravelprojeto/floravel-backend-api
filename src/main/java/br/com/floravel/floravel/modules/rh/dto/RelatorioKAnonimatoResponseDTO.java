package br.com.floravel.floravel.modules.rh.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RelatorioKAnonimatoResponseDTO {

    private String empresaId;
    private int parametroKMinimo;
    private long totalLicencasEmitidas;
    private long totalLicencasAtivadas;
    private double taxaAdesaoPercentual;
    private List<SetorAgregadoDTO> setoresElegiveis;
    private SetorAgregadoDTO indiceGeralAgrupadoKAnonimato;
    private String diretrizCompliance;
}
