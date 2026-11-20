package br.com.floravel.floravel.modules.psicologo.dto;

import br.com.floravel.floravel.modules.psicologo.model.Psicologo;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgendaPsicologoDTO {

    private String psicologoId;
    private String nome;
    private String crp;
    private List<String> diasDisponiveis;
    private List<String> horariosDisponiveis;
    private Integer duracaoSessaoMinutos;
    private Boolean recorrenciaSemanal;
    private String modalidadeVaga;

    public static AgendaPsicologoDTO fromEntity(Psicologo p) {
        return AgendaPsicologoDTO.builder()
                .psicologoId(p.getId())
                .nome(p.getUsuario() != null ? p.getUsuario().getNome() : null)
                .crp(p.getCrp())
                .diasDisponiveis(p.getDiasDisponiveis() != null ? p.getDiasDisponiveis() : new ArrayList<>())
                .horariosDisponiveis(p.getHorariosDisponiveis() != null ? p.getHorariosDisponiveis() : new ArrayList<>())
                .duracaoSessaoMinutos(p.getDuracaoSessaoMinutos() != null ? p.getDuracaoSessaoMinutos() : 50)
                .recorrenciaSemanal(p.getRecorrenciaSemanal() != null ? p.getRecorrenciaSemanal() : true)
                .modalidadeVaga(p.getModalidadeVaga())
                .build();
    }
}
