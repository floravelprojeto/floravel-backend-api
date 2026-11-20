package br.com.floravel.floravel.modules.onboarding.service;

public interface MotorDeRecomendacao {
    ResultadoRecomendacao recomendar(String principalDesafio, String faseMaternidade);

    record ResultadoRecomendacao(
            String temaPrioritario,
            String mensagemAcolhimento
    ) {}
}
