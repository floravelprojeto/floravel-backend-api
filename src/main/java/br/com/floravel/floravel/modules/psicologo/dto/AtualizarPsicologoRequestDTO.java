package br.com.floravel.floravel.modules.psicologo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AtualizarPsicologoRequestDTO {

    @Size(max = 150, message = "O nome não pode exceder 150 caracteres.")
    private String nome;

    private String telefone;
    private String cidade;
    private String estado;
    private String fotoUrl;
    private String biografia;

    @Size(max = 150)
    private String especialidade;

    @Size(max = 150)
    private String abordagem;

    @DecimalMin(value = "0.00", message = "O valor da consulta não pode ser negativo.")
    private BigDecimal valorConsulta;

    private List<String> graduacoes;
    private List<String> medalhasConquistadas;
    private String patenteDestaque;
}
