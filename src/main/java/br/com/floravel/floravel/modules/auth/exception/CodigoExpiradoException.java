package br.com.floravel.floravel.modules.auth.exception;

public class CodigoExpiradoException extends RuntimeException {
    public CodigoExpiradoException(String mensagem) {
        super(mensagem);
    }
}
