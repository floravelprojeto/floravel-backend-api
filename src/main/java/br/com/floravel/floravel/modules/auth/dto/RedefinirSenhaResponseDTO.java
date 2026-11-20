package br.com.floravel.floravel.modules.auth.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RedefinirSenhaResponseDTO {
    private boolean redefinida;
    private String mensagem;
    private String email;
}
