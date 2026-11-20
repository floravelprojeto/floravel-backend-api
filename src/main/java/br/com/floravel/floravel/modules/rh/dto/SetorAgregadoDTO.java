package br.com.floravel.floravel.modules.rh.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SetorAgregadoDTO {

    private String nomeSetor;
    private long colaboradorasAtivas;
    private boolean agrupadoPorKAnonimato;
}
