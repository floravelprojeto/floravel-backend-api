package br.com.floravel.floravel.domain.mae.dto;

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
