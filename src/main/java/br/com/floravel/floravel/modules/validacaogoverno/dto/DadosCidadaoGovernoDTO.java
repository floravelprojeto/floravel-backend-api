package br.com.floravel.floravel.modules.validacaogoverno.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDate;

/**
 * Representa o espelho estruturado dos dados oficiais retornados pela API da Receita Federal / Serpro Datavalid / Gov.br.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DadosCidadaoGovernoDTO {

    private String cpfMascarado;
    private String nomeOficial;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dataNascimentoOficial;

    /**
     * Sexo civil registrado no CPF junto à Receita Federal ("F" ou "M").
     */
    private String sexoRegistrado;

    private String situacaoCadastral;
    private String fonteConsulta;
    private boolean dataNascimentoConfere;
    private int idadeOficial;
}
