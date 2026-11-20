package br.com.floravel.floravel.modules.validacaogoverno.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GovernoValidacaoResponseDTO {

    private boolean cpfValido;
    private boolean aprovadoParaCadastroMae;
    private boolean menorDeIdade;
    private boolean abaixoIdadeMinima;
    private boolean acimaIdadeMaxima;
    private boolean requerResponsavelLegal;
    private boolean bloqueadoEspacoSeguro;
    private boolean divergenciaCadastral;
    private String codigoRegra;
    private String mensagemClinicaEtica;
    private List<String> canaisProtecaoEca;
    private DadosCidadaoGovernoDTO dadosCidadao;
}
