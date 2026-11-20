package br.com.floravel.floravel.modules.auth.client;

import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Valida tokens Google ID (JWT emitidos pelo Google Identity Services) junto ao endpoint oficial oauth2.googleapis.com.
 */
@Component
public class GoogleOAuthClient {

    private static final String TOKENINFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token=";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    @Value("${floravel.oauth.google.client-id:}")
    private String configuredClientId;

    public boolean isConfigured() {
        return configuredClientId != null && !configuredClientId.isBlank();
    }

    public String getConfiguredClientId() {
        return configuredClientId != null ? configuredClientId.trim() : "";
    }

    public GoogleUserInfo verificarIdToken(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new RegraDeNegocioException("Token OAuth Google não informado.");
        }

        try {
            String url = TOKENINFO_URL + URLEncoder.encode(idToken.trim(), StandardCharsets.UTF_8);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RegraDeNegocioException("Token Google inválido ou expirado.");
            }

            JsonNode root = objectMapper.readTree(response.body());
            String aud = root.path("aud").asText("");
            String email = root.path("email").asText("").trim().toLowerCase();
            boolean emailVerified = "true".equalsIgnoreCase(root.path("email_verified").asText("false"))
                    || root.path("email_verified").asBoolean(false);

            if (isConfigured() && !configuredClientId.trim().equals(aud)) {
                throw new RegraDeNegocioException("Token Google não pertence ao Client ID oficial da Florável.");
            }
            if (email.isBlank() || !emailVerified) {
                throw new RegraDeNegocioException("A conta Google precisa possuir um e-mail verificado.");
            }

            String nome = root.path("name").asText("");
            if (nome.isBlank()) {
                nome = email.substring(0, email.indexOf('@'));
            }
            String foto = root.path("picture").asText(null);

            return new GoogleUserInfo(email, nome, foto);
        } catch (RegraDeNegocioException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new RegraDeNegocioException("Erro ao validar autenticação Google: " + ex.getMessage());
        }
    }

    @Getter
    @RequiredArgsConstructor
    public static class GoogleUserInfo {
        private final String email;
        private final String nome;
        private final String fotoUrl;
    }
}
