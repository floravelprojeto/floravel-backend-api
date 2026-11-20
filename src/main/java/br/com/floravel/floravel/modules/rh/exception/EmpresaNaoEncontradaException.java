package br.com.floravel.floravel.modules.rh.exception;

public class EmpresaNaoEncontradaException extends RuntimeException {
    public EmpresaNaoEncontradaException(String mensagem) {
        super(mensagem);
    }

    public static EmpresaNaoEncontradaException porId(String id) {
        return new EmpresaNaoEncontradaException("Empresa corporativa não encontrada com o identificador: " + id);
    }
}
