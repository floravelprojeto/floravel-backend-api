package br.com.floravel.floravel.modules.storage.service;

import br.com.floravel.floravel.modules.storage.dto.PresignedUrlRequestDTO;
import br.com.floravel.floravel.modules.storage.dto.PresignedUrlResponseDTO;
import br.com.floravel.floravel.shared.aws.AwsCredenciaisResolver;
import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class StorageService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    @Value("${floravel.storage.bucket:floravel-media}")
    private String bucket;

    @Value("${floravel.storage.region:us-east-1}")
    private String region;

    @Value("${floravel.storage.endpoint:}")
    private String endpoint;

    @Value("${floravel.storage.public-base-url:}")
    private String publicBaseUrl;

    @Value("${floravel.storage.access-key:}")
    private String accessKey;

    @Value("${floravel.storage.secret-key:}")
    private String secretKey;

    @Value("${floravel.storage.session-token:}")
    private String sessionToken;

    @Value("${floravel.storage.path-style-access:true}")
    private boolean pathStyleAccess;

    @Value("${floravel.storage.presign-expiration-seconds:300}")
    private int presignExpirationSeconds;

    public PresignedUrlResponseDTO gerarPresignedUploadFoto(String usuarioId, PresignedUrlRequestDTO request) {
        if (request == null) {
            throw new RegraDeNegocioException("Requisição de upload inválida.");
        }

        String contentType = request.getContentType() == null
                ? ""
                : request.getContentType().trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_MIME_TYPES.contains(contentType)) {
            throw new RegraDeNegocioException("Tipo de imagem não permitido. Use JPEG, PNG ou WebP.");
        }

        Long size = request.getFileSizeBytes();
        if (size == null || size < 1 || size > MAX_FILE_SIZE_BYTES) {
            throw new RegraDeNegocioException("Tamanho de arquivo inválido. O limite é 5 MB.");
        }

        // R2/endpoint customizado não tem perfil de instância: exige chaves fixas.
        // Na AWS sem chaves, usa a cadeia padrão do SDK (ex.: LabInstanceProfile da EC2).
        if (!isBlank(endpoint) && !AwsCredenciaisResolver.usaChavesFixas(accessKey, secretKey)) {
            throw new IllegalStateException("Serviço de armazenamento S3/R2 não configurado (chaves ausentes).");
        }

        String sanitizedUser = sanitizeSegment(isBlank(usuarioId) ? "anon" : usuarioId);
        String sanitizedFile = sanitizeFileName(request.getFileName(), extensaoParaMime(contentType));
        String objectKey = "perfis/" + sanitizedUser + "/" + UUID.randomUUID() + "-" + sanitizedFile;
        int ttlSeconds = Math.max(60, presignExpirationSeconds);

        try (S3Presigner presigner = criarPresigner()) {
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .contentType(contentType)
                    .build();

            PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofSeconds(ttlSeconds))
                    .putObjectRequest(putRequest)
                    .build();

            PresignedPutObjectRequest presigned = presigner.presignPutObject(presignRequest);
            String uploadUrl = presigned.url().toString();
            String publicUrl = resolverPublicUrl(objectKey);

            return PresignedUrlResponseDTO.builder()
                    .uploadUrl(uploadUrl)
                    .publicUrl(publicUrl)
                    .objectKey(objectKey)
                    .expiresInSeconds(ttlSeconds)
                    .method("PUT")
                    .requiredHeaders(Map.of("Content-Type", contentType))
                    .build();
        }
    }

    protected S3Presigner criarPresigner() {
        S3Presigner.Builder builder = S3Presigner.builder()
                .region(Region.of(isBlank(region) ? "us-east-1" : region.trim()))
                .credentialsProvider(AwsCredenciaisResolver.resolver(accessKey, secretKey, sessionToken))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(pathStyleAccess)
                        .build());

        if (!isBlank(endpoint)) {
            builder.endpointOverride(URI.create(endpoint.trim()));
        }
        return builder.build();
    }

    private String resolverPublicUrl(String objectKey) {
        if (!isBlank(publicBaseUrl)) {
            String base = publicBaseUrl.trim().replaceAll("/+$", "");
            return base + "/" + objectKey;
        }
        if (!isBlank(endpoint)) {
            String ep = endpoint.trim().replaceAll("/+$", "");
            return ep + "/" + bucket + "/" + objectKey;
        }
        String reg = isBlank(region) ? "us-east-1" : region.trim();
        return "https://" + bucket + ".s3." + reg + ".amazonaws.com/" + objectKey;
    }

    private String sanitizeSegment(String value) {
        return value.replaceAll("[^a-zA-Z0-9_-]", "-");
    }

    private String sanitizeFileName(String rawName, String fallbackExt) {
        String base = rawName == null ? "avatar" : rawName.trim();
        int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        base = base.replaceAll("[^a-zA-Z0-9._-]", "-").replaceAll("-{2,}", "-");
        if (base.isEmpty() || base.equals(".")) {
            base = "avatar";
        }
        if (!base.contains(".")) {
            base = base + "." + fallbackExt;
        }
        return base.toLowerCase(Locale.ROOT);
    }

    private String extensaoParaMime(String contentType) {
        return switch (contentType) {
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> "jpg";
        };
    }

    private boolean isBlank(String val) {
        return val == null || val.trim().isEmpty();
    }
}
