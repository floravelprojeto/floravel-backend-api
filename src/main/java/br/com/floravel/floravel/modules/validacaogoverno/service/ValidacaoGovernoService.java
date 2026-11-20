package br.com.floravel.floravel.modules.validacaogoverno.service;

import br.com.floravel.floravel.modules.validacaogoverno.client.GovernoIdentidadeClient;
import br.com.floravel.floravel.shared.util.CpfUtil;

import br.com.floravel.floravel.modules.validacaogoverno.dto.DadosCidadaoGovernoDTO;
import br.com.floravel.floravel.modules.validacaogoverno.dto.GovernoValidacaoRequestDTO;
import br.com.floravel.floravel.modules.validacaogoverno.dto.GovernoValidacaoResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ValidacaoGovernoService {

    private static final int IDADE_MINIMA_ABSOLUTA = 13;
    private static final int IDADE_MAIORIDADE = 18;
    private static final int IDADE_MAXIMA_MATERNA = 80;

    private static final List<String> CANAIS_PROTECAO_ECA = List.of(
            "Disque 100 — Direitos Humanos (24h, gratuito e sigiloso)",
            "Ligue 180 — Central de Atendimento à Mulher",
            "Conselho Tutelar e CRAS do Município",
            "UBS / SUS — Acolhimento Pré-Natal Prioritário"
    );

    private final GovernoIdentidadeClient governoClient;

    public GovernoValidacaoResponseDTO validarIdentidade(GovernoValidacaoRequestDTO request) {
        String cpfLimpo = CpfUtil.limpar(request.getCpf());

        if (!CpfUtil.isValido(cpfLimpo)) {
            return GovernoValidacaoResponseDTO.builder()
                    .cpfValido(false)
                    .aprovadoParaCadastroMae(false)
                    .codigoRegra("CPF_INVALIDO_MODULO_11")
                    .mensagemClinicaEtica("O CPF informado é inválido. Verifique os 11 dígitos antes de prosseguir com a consulta governamental.")
                    .canaisProtecaoEca(List.of())
                    .build();
        }

        DadosCidadaoGovernoDTO cidadao = governoClient.consultarReceitaFederal(
                cpfLimpo,
                request.getDataNascimentoInformada(),
                request.getNomeInformado()
        );

        boolean sexoMasculino = "M".equalsIgnoreCase(cidadao.getSexoRegistrado());
        if (sexoMasculino) {
            return GovernoValidacaoResponseDTO.builder()
                    .cpfValido(true)
                    .aprovadoParaCadastroMae(false)
                    .bloqueadoEspacoSeguro(true)
                    .divergenciaCadastral(!cidadao.isDataNascimentoConfere())
                    .codigoRegra("ESPACO_SEGURO_EXCLUSIVO_MAES")
                    .mensagemClinicaEtica(
                            "As Rodas de Conversa e a Comunidade Florável constituem um ambiente clínico protegido e exclusivo para mulheres no ciclo gravídico-puerperal, garantindo a intimidade durante o pós-parto e a amamentação. Para apoio à parentalidade, procure os serviços públicos ou acompanhamento individual especializado."
                    )
                    .canaisProtecaoEca(List.of())
                    .dadosCidadao(cidadao)
                    .build();
        }

        int idade = cidadao.getIdadeOficial();
        boolean divergente = !cidadao.isDataNascimentoConfere();

        if (idade < IDADE_MINIMA_ABSOLUTA) {
            return GovernoValidacaoResponseDTO.builder()
                    .cpfValido(true)
                    .aprovadoParaCadastroMae(false)
                    .menorDeIdade(true)
                    .abaixoIdadeMinima(true)
                    .divergenciaCadastral(divergente)
                    .codigoRegra("INFANCIA_MENOR_13_ECA")
                    .mensagemClinicaEtica(
                            "Identificamos via base oficial que a idade cadastral é inferior a 13 anos. Pelo ECA, gestação ou maternidade na infância exige proteção integral e presencial imediata pela rede pública de assistência."
                    )
                    .canaisProtecaoEca(CANAIS_PROTECAO_ECA)
                    .dadosCidadao(cidadao)
                    .build();
        }

        if (idade > IDADE_MAXIMA_MATERNA) {
            return GovernoValidacaoResponseDTO.builder()
                    .cpfValido(true)
                    .aprovadoParaCadastroMae(false)
                    .acimaIdadeMaxima(true)
                    .divergenciaCadastral(divergente)
                    .codigoRegra("IDADE_ACIMA_MAXIMO_PERMITIDO")
                    .mensagemClinicaEtica("A data de nascimento oficial vinculada ao CPF ultrapassa o limite biológico máximo cadastrado (80 anos).")
                    .canaisProtecaoEca(List.of())
                    .dadosCidadao(cidadao)
                    .build();
        }

        if (idade < IDADE_MAIORIDADE) {
            String avisoDivergencia = divergente
                    ? "Divergência identificada: a data de nascimento informada foi corrigida pela base oficial da Receita Federal (" + idade + " anos). "
                    : "";
            return GovernoValidacaoResponseDTO.builder()
                    .cpfValido(true)
                    .aprovadoParaCadastroMae(true)
                    .menorDeIdade(true)
                    .requerResponsavelLegal(true)
                    .divergenciaCadastral(divergente)
                    .codigoRegra("MENOR_EXIGE_RESPONSAVEL_ECA_ART_17")
                    .mensagemClinicaEtica(
                            avisoDivergencia
                                    + "Mãe adolescente (" + idade + " anos): conforme o ECA (Art. 17) e LGPD (Art. 14), é necessário vincular um responsável legal para consentimento. O responsável autoriza o uso da plataforma, mas NÃO terá acesso às suas conversas íntimas nas rodas."
                    )
                    .canaisProtecaoEca(CANAIS_PROTECAO_ECA)
                    .dadosCidadao(cidadao)
                    .build();
        }

        return GovernoValidacaoResponseDTO.builder()
                .cpfValido(true)
                .aprovadoParaCadastroMae(true)
                .menorDeIdade(false)
                .requerResponsavelLegal(false)
                .bloqueadoEspacoSeguro(false)
                .divergenciaCadastral(divergente)
                .codigoRegra("APROVADA_MAIOR_IDADE")
                .mensagemClinicaEtica(
                        divergente
                                ? "Identidade validada na base oficial, com ajuste automático da data de nascimento conforme registro da Receita Federal."
                                : "Identidade civil e elegibilidade ao Espaço Seguro Florável confirmadas com sucesso."
                )
                .canaisProtecaoEca(List.of())
                .dadosCidadao(cidadao)
                .build();
    }

    public String getProvedorAtivo() {
        return governoClient.getNomeProvedor();
    }
}
