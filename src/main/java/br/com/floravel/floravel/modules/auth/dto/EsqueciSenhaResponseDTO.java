package br.com.floravel.floravel.modules.auth.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EsqueciSenhaResponseDTO {
    private String mensagem;
    private String email;
    private int expiracaoMinutos;
}
