package br.com.floravel.floravel.modules.rh.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AtualizarEmpresaRequestDTO {

    @NotBlank(message = "O nome da empresa é obrigatório.")
    @Size(max = 150, message = "O nome da empresa deve ter no máximo 150 caracteres.")
    private String nome;

    @NotBlank(message = "O CNPJ da empresa é obrigatório.")
    @Pattern(
            regexp = "^(\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2}|\\d{14})$",
            message = "CNPJ inválido. Informe 14 dígitos ou o formato XX.XXX.XXX/XXXX-XX."
    )
    private String cnpj;
}
