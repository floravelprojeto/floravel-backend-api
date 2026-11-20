package br.com.floravel.floravel.modules.auth.exception;

public class CodigoInvalidoException extends RuntimeException {
    public CodigoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
