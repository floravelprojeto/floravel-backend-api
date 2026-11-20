package br.com.floravel.floravel.modules.validacaogoverno.client;

import br.com.floravel.floravel.shared.util.CpfUtil;

import br.com.floravel.floravel.modules.validacaogoverno.dto.DadosCidadaoGovernoDTO;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.Period;

/**
 * Implementação determinística de homologação/Demo Day para o contrato governamental.
 * Simula respostas idênticas às da base oficial CPF/Receita Federal até a ativação das chaves Serpro/Gov.br.
 */
@Component
@ConditionalOnProperty(name = "floravel.governo.provider", havingValue = "SIMULADO", matchIfMissing = true)
public class SimuladoGovernoIdentidadeClient implements GovernoIdentidadeClient {

    public static final String CPF_DEMO_ADULTA = "39053344705";
    public static final String CPF_DEMO_MENOR_15 = "14582931065";
    public static final String CPF_DEMO_MASCULINO = "52998224725";
    public static final String CPF_DEMO_INFANCIA_11 = "28491053093";

    @Override
    public DadosCidadaoGovernoDTO consultarReceitaFederal(String cpfLimpo, LocalDate dataNascimentoInformada, String nomeInformado) {
        LocalDate hoje = LocalDate.now();
        String nomeFallback = (nomeInformado != null && !nomeInformado.isBlank())
                ? nomeInformado.trim().toUpperCase()
                : "MARIANA SILVA";

        LocalDate dataOficial;
        String sexo;
        String nomeOficial;

        if (CPF_DEMO_MENOR_15.equals(cpfLimpo)) {
            nomeOficial = "JULIA MENDES OLIVEIRA";
            dataOficial = hoje.minusYears(15).minusMonths(2);
            sexo = "F";
        } else if (CPF_DEMO_MASCULINO.equals(cpfLimpo)) {
            nomeOficial = "CARLOS EDUARDO FERREIRA";
            dataOficial = LocalDate.of(1992, 3, 15);
            sexo = "M";
        } else if (CPF_DEMO_INFANCIA_11.equals(cpfLimpo)) {
            nomeOficial = "SOFIA COSTA";
            dataOficial = hoje.minusYears(11).minusMonths(1);
            sexo = "F";
        } else {
            nomeOficial = nomeFallback;
            dataOficial = dataNascimentoInformada != null ? dataNascimentoInformada : LocalDate.of(1996, 5, 20);
            sexo = "F";
        }

        boolean confere = dataNascimentoInformada == null || dataNascimentoInformada.equals(dataOficial);
        int idadeOficial = Period.between(dataOficial, hoje).getYears();

        return DadosCidadaoGovernoDTO.builder()
                .cpfMascarado(CpfUtil.mascararLgpd(cpfLimpo))
                .nomeOficial(nomeOficial)
                .dataNascimentoOficial(dataOficial)
                .sexoRegistrado(sexo)
                .situacaoCadastral("REGULAR")
                .fonteConsulta("RECEITA_FEDERAL_SERPRO_SIMULADO")
                .dataNascimentoConfere(confere)
                .idadeOficial(idadeOficial)
                .build();
    }

    @Override
    public String getNomeProvedor() {
        return "SIMULADO_DEMO_DAY";
    }
}
