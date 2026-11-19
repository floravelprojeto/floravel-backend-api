package br.com.floravel.floravel.common.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Serviço stateless de emissão e validação de JWT (HS256 / HMAC-SHA256)
 * com verificação de assinatura em tempo constante e expiração configurável.
 */
@Slf4j
@Service
public class JwtService {

    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final String FALLBACK_DEV_SECRET = "floravel-dev-jwt-hs256-secret-2026-change-in-prod";
    private static final Base64.Encoder B64_URL_ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_URL_DEC = Base64.getUrlDecoder();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String jwtSecretProperty;
    private final long expirationHours;

    private byte[] secretKeyBytes;

    public JwtService(
            @Value("${floravel.security.jwt-secret:}") String jwtSecretProperty,
            @Value("${floravel.security.jwt-expiration-hours:24}") long expirationHours
    ) {
        this.jwtSecretProperty = jwtSecretProperty;
        this.expirationHours = Math.max(expirationHours, 1);
        this.secretKeyBytes = derivarChave(jwtSecretProperty);
    }

    @PostConstruct
    void init() {
        this.secretKeyBytes = derivarChave(jwtSecretProperty);
        if (jwtSecretProperty == null || jwtSecretProperty.isBlank()) {
            log.info("[JWT HS256] Usando segredo padrão de desenvolvimento. Configure FLORAVEL_JWT_SECRET em produção.");
        } else {
            log.info("[JWT HS256] Segredo JWT carregado via variável de ambiente.");
        }
    }

    private byte[] derivarChave(String secret) {
        try {
            String raw = (secret == null || secret.isBlank()) ? FALLBACK_DEV_SECRET : secret.trim();
            return MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao inicializar chave JWT", e);
        }
    }

    public String gerarToken(String usuarioId, String perfilId, String codigoPublico, String role) {
        try {
            long nowSec = Instant.now().getEpochSecond();
            long expSec = nowSec + (expirationHours * 3600L);

            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("sub", usuarioId);
            claims.put("perfilId", perfilId);
            claims.put("codigoPublico", codigoPublico);
            claims.put("role", role != null ? role.toUpperCase() : "MAE");
            claims.put("iat", nowSec);
            claims.put("exp", expSec);

            String headerB64 = B64_URL_ENC.encodeToString(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
            String payloadB64 = B64_URL_ENC.encodeToString(objectMapper.writeValueAsBytes(claims));
            String signingInput = headerB64 + "." + payloadB64;
            String signatureB64 = assinarHmac(signingInput);

            return signingInput + "." + signatureB64;
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao gerar token JWT", e);
        }
    }

    public JwtClaims validarToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String[] parts = token.trim().split("\\.");
        if (parts.length != 3) {
            return null;
        }

        try {
            String signingInput = parts[0] + "." + parts[1];
            String expectedSig = assinarHmac(signingInput);
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }

            byte[] payloadBytes = B64_URL_DEC.decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payloadBytes, MAP_TYPE);

            Object expObj = claims.get("exp");
            long expSec = expObj instanceof Number n ? n.longValue() : 0L;
            if (expSec <= Instant.now().getEpochSecond()) {
                return null;
            }

            String sub = asString(claims.get("sub"));
            String perfilId = asString(claims.get("perfilId"));
            String codigoPublico = asString(claims.get("codigoPublico"));
            String role = asString(claims.get("role"));

            if (sub == null || sub.isBlank()) {
                return null;
            }

            return new JwtClaims(sub, perfilId, codigoPublico, role);
        } catch (Exception e) {
            return null;
        }
    }

    private String assinarHmac(String input) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretKeyBytes, "HmacSHA256"));
        byte[] sig = mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
        return B64_URL_ENC.encodeToString(sig);
    }

    private String asString(Object v) {
        return v != null ? String.valueOf(v) : null;
    }

    @Getter
    @RequiredArgsConstructor
    public static class JwtClaims {
        private final String usuarioId;
        private final String perfilId;
        private final String codigoPublico;
        private final String role;
    }
}
