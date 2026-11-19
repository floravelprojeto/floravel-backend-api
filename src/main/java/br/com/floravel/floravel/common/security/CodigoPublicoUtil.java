package br.com.floravel.floravel.common.security;

import java.security.SecureRandom;

/**
 * Gerador de Código Público Opaco (#FLR-XXXXXX / FLR-XXXXXX) para exibição segura em UI,
 * rodas de conversa e denúncias, evitando expor UUIDs internos, IDs sequenciais ou CPF (OWASP Dual-ID).
 */
public final class CodigoPublicoUtil {

    private static final String ALFABETO = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int TAMANHO_SUFIXO = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private CodigoPublicoUtil() {}

    public static String gerarCodigoPublico() {
        StringBuilder sb = new StringBuilder("FLR-");
        for (int i = 0; i < TAMANHO_SUFIXO; i++) {
            sb.append(ALFABETO.charAt(RANDOM.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }

    public static String normalizar(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return null;
        }
        String limpo = codigo.trim().toUpperCase();
        if (limpo.startsWith("#")) {
            limpo = limpo.substring(1);
        }
        return limpo;
    }

    public static String formatarExibicao(String codigo) {
        String norm = normalizar(codigo);
        if (norm == null) return null;
        return "#" + norm;
    }
}
