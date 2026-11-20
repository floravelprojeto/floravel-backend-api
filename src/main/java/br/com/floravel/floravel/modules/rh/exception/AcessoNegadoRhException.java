package br.com.floravel.floravel.modules.rh.exception;

public class AcessoNegadoRhException extends RuntimeException {
    public AcessoNegadoRhException(String mensagem) {
        super(mensagem);
    }
}
