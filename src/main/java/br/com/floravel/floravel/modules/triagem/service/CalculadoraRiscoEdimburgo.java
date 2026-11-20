package br.com.floravel.floravel.modules.triagem.service;

import br.com.floravel.floravel.modules.triagem.dto.ItemRespostaDTO;
import br.com.floravel.floravel.modules.triagem.exception.TriagemInvalidaException;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class CalculadoraRiscoEdimburgo implements CalculadoraRiscoTriagem {

    private static final int QUESTOES_ESCALA_TOTAL = 10;
    private static final int QUESTAO_IDEACAO_SUICIDA = 10;

    @Override
    public ResultadoCalculoTriagem calcular(List<ItemRespostaDTO> respostas) {
        if (respostas == null || respostas.isEmpty()) {
            throw new TriagemInvalidaException("A triagem precisa conter ao menos uma resposta válida.");
        }

        Set<Integer> questoesProcessadas = new HashSet<>();
        int pontuacaoTotal = 0;
        boolean alertaUrgente = false;

        for (ItemRespostaDTO item : respostas) {
            if (!questoesProcessadas.add(item.getNumeroQuestao())) {
                throw new TriagemInvalidaException("Questão duplicada informada no formulário: #" + item.getNumeroQuestao());
            }

            pontuacaoTotal += item.getValorResposta();

            // Protocolo EPDS: Questão 10 refere-se a pensamentos de autoagressão
            if (item.getNumeroQuestao() == QUESTAO_IDEACAO_SUICIDA && item.getValorResposta() > 0) {
                alertaUrgente = true;
            }
        }

        String nivelRisco = classificarNivelRisco(pontuacaoTotal, alertaUrgente);
        String orientacao = gerarOrientacaoClinica(nivelRisco, alertaUrgente);

        return new ResultadoCalculoTriagem(pontuacaoTotal, nivelRisco, alertaUrgente, orientacao);
    }

    private String classificarNivelRisco(int pontuacaoTotal, boolean alertaUrgente) {
        // EPDS (Cox, Holden & Sagovsky, 1987 / DGS 2005): pontuação >= 12 indica probabilidade de depressão
        if (alertaUrgente || pontuacaoTotal >= 12) {
            return "ALTO";
        }
        if (pontuacaoTotal >= 10) {
            return "MODERADO";
        }
        return "BAIXO";
    }

    private String gerarOrientacaoClinica(String nivelRisco, boolean alertaUrgente) {
        if (alertaUrgente) {
            return "Identificamos sinais de sofrimento agudo. A Florável recomenda acolhimento profissional prioritário com nossas psicólogas parceiras. (A EPDS complementa, mas não substitui a avaliação clínica.)";
        }
        return switch (nivelRisco) {
            case "ALTO" -> "Pontuação igual ou superior a 12 na EPDS, indicando probabilidade de sofrimento depressivo pós-parto. Sugerimos avaliação clínica com psicóloga parceira e participação nas rodas de escuta mútua.";
            case "MODERADO" -> "Sinais leves a moderados de sobrecarga emocional (10–11 pontos na EPDS). Participar das rodas de conversa semanais e acompanhar sua evolução clínica pode trazer alívio e acolhimento.";
            default -> "Seu bem-estar está equilibrado neste momento. Continue reservando pausas de autocuidado e lembre-se de que a EPDS complementa, sem substituir, o olhar clínico.";
        };
    }
}
