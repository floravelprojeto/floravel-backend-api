package br.com.floravel.floravel.domain.validacaogoverno;

import br.com.floravel.floravel.domain.validacaogoverno.dto.DadosCidadaoGovernoDTO;

import java.time.LocalDate;

/**
 * Contrato de integração com APIs governamentais de verificação civil (Receita Federal / Serpro Datavalid / Gov.br).
 */
public interface GovernoIdentidadeClient {

    /**
     * Consulta o registro civil oficial pelo CPF para validar sexo cadastrado e data de nascimento real.
     */
    DadosCidadaoGovernoDTO consultarReceitaFederal(String cpfLimpo, LocalDate dataNascimentoInformada, String nomeInformado);

    String getNomeProvedor();
}
