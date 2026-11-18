package br.com.floravel.floravel.domain.validacaogoverno;

/**
 * Utilitário para higienização, mascaramento LGPD e validação matemática (Módulo 11) de CPF brasileiro.
 */
public final class CpfUtil {

    private CpfUtil() {}

    public static String limpar(String cpf) {
        if (cpf == null) return "";
        return cpf.replaceAll("\\D", "");
    }

    public static String mascararLgpd(String cpf) {
        String limpo = limpar(cpf);
        if (limpo.length() != 11) return "***";
        return "***." + limpo.substring(3, 6) + "." + limpo.substring(6, 9) + "-**";
    }

    public static boolean isValido(String cpf) {
        String d = limpar(cpf);
        if (d.length() != 11) return false;

        // Rejeita sequências repetidas conhecidas (000..., 111..., etc.)
        if (d.chars().distinct().count() == 1) return false;

        int soma1 = 0;
        for (int i = 0; i < 9; i++) {
            soma1 += Character.getNumericValue(d.charAt(i)) * (10 - i);
        }
        int digito1 = (soma1 * 10 % 11) % 10;
        if (digito1 != Character.getNumericValue(d.charAt(9))) return false;

        int soma2 = 0;
        for (int i = 0; i < 10; i++) {
            soma2 += Character.getNumericValue(d.charAt(i)) * (11 - i);
        }
        int digito2 = (soma2 * 10 % 11) % 10;
        return digito2 == Character.getNumericValue(d.charAt(10));
    }
}
