package br.com.floravel.floravel.modules.psicologo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CadastroPsicologoRequestDTO {

    @NotBlank(message = "O nome da psicóloga é obrigatório.")
    @Size(max = 150, message = "O nome não pode exceder 150 caracteres.")
    private String nome;

    @NotBlank(message = "O e-mail é obrigatório.")
    @Email(message = "Formato de e-mail inválido.")
    private String email;

    @NotBlank(message = "A senha é obrigatória.")
    @Size(min = 6, max = 100, message = "A senha deve conter no mínimo 6 caracteres.")
    private String senha;

    @NotBlank(message = "O registro CRP é obrigatório para atuação clínica na plataforma.")
    @Size(max = 50, message = "O CRP não pode exceder 50 caracteres.")
    private String crp;

    private String telefone;
    private String cidade;
    private String estado;
    private String fotoUrl;
    private String biografia;
    private String especialidade;
    private String abordagem;
    private List<String> graduacoes;

    @DecimalMin(value = "0.00", message = "O valor da consulta não pode ser negativo.")
    private BigDecimal valorConsulta;
}
