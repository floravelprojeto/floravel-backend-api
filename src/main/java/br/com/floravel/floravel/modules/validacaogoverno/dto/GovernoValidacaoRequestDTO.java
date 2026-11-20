package br.com.floravel.floravel.modules.validacaogoverno.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GovernoValidacaoRequestDTO {

    @NotBlank(message = "O CPF é obrigatório para consulta governamental")
    private String cpf;

    @Past(message = "A data de nascimento deve ser uma data válida no passado")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dataNascimentoInformada;

    private String nomeInformado;
}
