package br.com.floravel.floravel.modules.mae.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AtualizacaoMaeRequestDTO {

    @Size(max = 150, message = "O nome não pode exceder 150 caracteres")
    private String nome;

    @Size(max = 30, message = "O telefone não pode exceder 30 caracteres")
    private String telefone;

    @Size(max = 500, message = "A URL da foto não pode exceder 500 caracteres")
    private String fotoUrl;

    @Size(max = 100, message = "A cidade não pode exceder 100 caracteres")
    private String cidade;

    @Size(max = 50, message = "O estado não pode exceder 50 caracteres")
    private String estado;

    @Past(message = "A data de nascimento deve ser uma data válida no passado")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dataNascimento;
}
