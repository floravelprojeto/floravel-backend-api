package br.com.floravel.floravel.modules.mae.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResponsavelLegalDTO {

    @NotBlank(message = "O nome do responsável é obrigatório para menores de 18 anos.")
    @Size(max = 150, message = "O nome do responsável não pode exceder 150 caracteres.")
    private String nome;

    @NotBlank(message = "O CPF do responsável é obrigatório para menores de 18 anos.")
    @Size(max = 14, message = "O CPF deve ter no máximo 14 caracteres.")
    private String cpf;

    @NotBlank(message = "O grau de parentesco deve ser informado (ex: Mãe, Pai, Avó, Tutor Legal).")
    @Size(max = 50, message = "O parentesco não pode exceder 50 caracteres.")
    private String parentesco;

    @NotBlank(message = "O telefone de contato do responsável é obrigatório.")
    @Size(max = 30, message = "O telefone do responsável não pode exceder 30 caracteres.")
    private String telefone;

    @Size(max = 150, message = "O e-mail não pode exceder 150 caracteres.")
    private String email;

    @Builder.Default
    private Boolean consentimentoAceito = true;
}
