package br.com.floravel.floravel.modules.rh.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConviteLicencaRequestDTO {

    @NotBlank(message = "O ID da empresa é obrigatório.")
    private String empresaId;

    @NotBlank(message = "O nome da colaboradora é obrigatório.")
    private String nomeColaboradora;

    @NotBlank(message = "O e-mail corporativo é obrigatório.")
    @Email(message = "Formato de e-mail corporativo inválido.")
    private String emailCorporativo;

    @NotBlank(message = "O departamento é obrigatório.")
    private String departamento;
}
