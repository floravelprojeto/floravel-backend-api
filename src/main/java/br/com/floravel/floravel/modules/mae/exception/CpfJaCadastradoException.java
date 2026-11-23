package br.com.floravel.floravel.modules.mae.exception;

public class CpfJaCadastradoException extends RuntimeException {

    public CpfJaCadastradoException() {
        super("Este CPF já está cadastrado na plataforma Florável.");
    }
}
