package br.com.floravel.floravel.modules.onboarding.exception;

public class OnboardingNaoEncontradoException extends RuntimeException {
    public OnboardingNaoEncontradoException(String maeId) {
        super("Questionário inicial de personalização não encontrado para a mãe com ID: " + maeId);
    }
}
