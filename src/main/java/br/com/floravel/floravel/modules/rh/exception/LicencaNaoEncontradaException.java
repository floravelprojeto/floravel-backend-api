package br.com.floravel.floravel.modules.rh.exception;

public class LicencaNaoEncontradaException extends RuntimeException {
    public LicencaNaoEncontradaException(String mensagem) {
        super(mensagem);
    }

    public static LicencaNaoEncontradaException porId(String id) {
        return new LicencaNaoEncontradaException("Licença corporativa não encontrada com o identificador: " + id);
    }
}
