package br.com.floravel.floravel.modules.mae.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SinalizacaoMenorRequestDTO {
    private String responsavelNome;
    private String responsavelTelefone;
    private String responsavelParentesco;
}
