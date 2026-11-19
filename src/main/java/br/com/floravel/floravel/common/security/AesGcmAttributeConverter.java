package br.com.floravel.floravel.common.security;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Conversor JPA com criptografia autenticada AES-256-GCM para dados pessoais sensíveis em repouso (LGPD Art. 46).
 * Valores já persistidos sem o prefixo "enc:v1:" continuam legíveis por retrocompatibilidade e são criptografados ao atualizar.
 */
@Slf4j
@Converter
public class AesGcmAttributeConverter implements AttributeConverter<String, String> {

    private static final String PREFIXO_V1 = "enc:v1:";
    private static final String ALGORITMO = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final String FALLBACK_DEV_SECRET = "floravel-dev-lgpd-aes256-key-2026-changeme-in-prod";
    private static final SecureRandom RANDOM = new SecureRandom();

    private static volatile byte[] chaveAes256 = derivarChaveSha256(FALLBACK_DEV_SECRET);

    public static void configurarChave(String secret) {
        if (secret != null && !secret.isBlank()) {
            chaveAes256 = derivarChaveSha256(secret.trim());
        } else {
            chaveAes256 = derivarChaveSha256(FALLBACK_DEV_SECRET);
        }
    }

    private static byte[] derivarChaveSha256(String secret) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(secret.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao inicializar chave AES-256-GCM", e);
        }
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null || attribute.isBlank()) {
            return attribute;
        }
        if (attribute.startsWith(PREFIXO_V1)) {
            return attribute;
        }
        try {
            byte[] iv = new byte[IV_BYTES];
            RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITMO);
            SecretKeySpec keySpec = new SecretKeySpec(chaveAes256, "AES");
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new GCMParameterSpec(TAG_BITS, iv));

            byte[] cipherText = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));
            ByteBuffer buffer = ByteBuffer.allocate(iv.length + cipherText.length);
            buffer.put(iv);
            buffer.put(cipherText);

            return PREFIXO_V1 + Base64.getEncoder().encodeToString(buffer.array());
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao criptografar campo sensível LGPD", e);
        }
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return dbData;
        }
        if (!dbData.startsWith(PREFIXO_V1)) {
            return dbData;
        }
        try {
            byte[] payload = Base64.getDecoder().decode(dbData.substring(PREFIXO_V1.length()));
            if (payload.length <= IV_BYTES) {
                return dbData;
            }
            byte[] iv = new byte[IV_BYTES];
            byte[] cipherText = new byte[payload.length - IV_BYTES];
            System.arraycopy(payload, 0, iv, 0, IV_BYTES);
            System.arraycopy(payload, IV_BYTES, cipherText, 0, cipherText.length);

            Cipher cipher = Cipher.getInstance(ALGORITMO);
            SecretKeySpec keySpec = new SecretKeySpec(chaveAes256, "AES");
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new GCMParameterSpec(TAG_BITS, iv));

            byte[] plainBytes = cipher.doFinal(cipherText);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("Falha ao descriptografar campo LGPD (chave divergente ou dado legado): {}", e.getMessage());
            return dbData;
        }
    }

    @Component
    static class KeyInitializer {
        private final String encryptionKey;

        KeyInitializer(@Value("${floravel.security.encryption-key:}") String encryptionKey) {
            this.encryptionKey = encryptionKey;
        }

        @PostConstruct
        void init() {
            if (encryptionKey == null || encryptionKey.isBlank()) {
                log.info("[LGPD AES-256-GCM] Usando chave de criptografia padrão de desenvolvimento. Configure FLORAVEL_ENCRYPTION_KEY em produção.");
            } else {
                log.info("[LGPD AES-256-GCM] Chave customizada de criptografia carregada via variável de ambiente.");
            }
            configurarChave(encryptionKey);
        }
    }
}
