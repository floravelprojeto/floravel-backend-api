package br.com.floravel.floravel.modules.triagem.service;

import br.com.floravel.floravel.modules.triagem.dto.ItemRespostaDTO;

import java.util.List;

public interface CalculadoraRiscoTriagem {
    ResultadoCalculoTriagem calcular(List<ItemRespostaDTO> respostas);

    record ResultadoCalculoTriagem(
            int pontuacaoTotal,
            String nivelRisco,
            boolean alertaUrgente,
            String orientacaoClinica
    ) {}
}
