package br.com.floravel.floravel.shared.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Utilitário para higienização, mascaramento LGPD, hash HMAC-SHA256 único
 * e validação matemática (Módulo 11) de CPF brasileiro.
 */
public final class CpfUtil {

    private static final String DEFAULT_PEPPER = "floravel-lgpd-cpf-unique-pepper-v1";

    private CpfUtil() {}

    public static String limpar(String cpf) {
        if (cpf == null) return "";
        return cpf.replaceAll("\\D", "");
    }

    /**
     * Mascaramento forte LGPD: preserva apenas os 2 dígitos verificadores finais (***.***.***-XX),
     * tornando matematicamente inviável a reconstrução do CPF original em caso de vazamento.
     */
    public static String mascararLgpd(String cpf) {
        String limpo = limpar(cpf);
        if (limpo.length() != 11) return "***";
        return "***.***.***-" + limpo.substring(9, 11);
    }

    /**
     * Gera um hash criptográfico determinístico (HMAC-SHA256) para garantir unicidade do CPF
     * no banco de dados sem armazenar o documento em claro.
     */
    public static String gerarHashUnico(String cpf, String secretKey) {
        String limpo = limpar(cpf);
        if (limpo.length() != 11) return null;
        String keyMaterial = (secretKey != null && !secretKey.isBlank()) ? secretKey : DEFAULT_PEPPER;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(keyMaterial.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] rawHmac = mac.doFinal(limpo.getBytes(StandardCharsets.UTF_8));
            return toHex(rawHmac);
        } catch (Exception e) {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] hash = digest.digest((keyMaterial + ":" + limpo).getBytes(StandardCharsets.UTF_8));
                return toHex(hash);
            } catch (Exception ex) {
                throw new IllegalStateException("Falha ao gerar hash seguro de CPF.", ex);
            }
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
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
