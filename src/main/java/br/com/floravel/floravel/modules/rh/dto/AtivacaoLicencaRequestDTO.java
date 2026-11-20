package br.com.floravel.floravel.modules.rh.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AtivacaoLicencaRequestDTO {

    @NotBlank(message = "O token de convite é obrigatório.")
    private String tokenConvite;

    @NotBlank(message = "O ID da conta pessoal da mãe é obrigatório para vincular a portabilidade.")
    private String maeId;
}
