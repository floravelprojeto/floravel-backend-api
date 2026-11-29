package br.com.floravel.floravel.modules.auth.service;

import br.com.floravel.floravel.shared.aws.AwsCredenciaisResolver;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.lambda.LambdaClient;
import software.amazon.awssdk.services.lambda.model.InvocationType;
import software.amazon.awssdk.services.lambda.model.InvokeRequest;
import software.amazon.awssdk.services.lambda.model.InvokeResponse;

import java.util.HashMap;
import java.util.Map;

/**
 * Serviço responsável por invocar a AWS Lambda de forma assíncrona (Event-Driven)
 * para envio de e-mails transacionais (confirmação, boas-vindas, redefinição de senha).
 */
@Slf4j
@Service
public class AwsLambdaEmailDispatcher {

    @Value("${floravel.lambda.email.enabled:false}")
    private boolean enabled;

    @Value("${floravel.lambda.email.function-name:floravel-enviar-email-notificacao}")
    private String functionName;

    @Value("${floravel.lambda.region:us-east-1}")
    private String region;

    @Value("${floravel.lambda.access-key:}")
    private String accessKey;

    @Value("${floravel.lambda.secret-key:}")
    private String secretKey;

    @Value("${floravel.lambda.session-token:}")
    private String sessionToken;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Habilitada por FLORAVEL_LAMBDA_EMAIL_ENABLED. Sem chaves fixas, as credenciais vêm da
     * cadeia padrão do SDK (ex.: LabInstanceProfile da EC2). Se a invocação falhar, o
     * EmailService cai para o SMTP.
     */
    public boolean isConfigured() {
        return enabled;
    }

    /**
     * Envia evento para a AWS Lambda executar em segundo plano (InvocationType.EVENT).
     * O servidor EC2 não fica bloqueado esperando o envio do e-mail.
     */
    public boolean dispararEmailViaLambda(String tipo, String destinatario, String nome, String codigo, String assunto, String html) {
        if (!isConfigured()) {
            return false;
        }

        try {
            Map<String, Object> payloadMap = new HashMap<>();
            payloadMap.put("tipo", tipo);
            payloadMap.put("destinatario", destinatario);
            payloadMap.put("nome", nome);
            payloadMap.put("codigo", codigo);
            payloadMap.put("assunto", assunto);
            payloadMap.put("html", html);

            String payloadJson = objectMapper.writeValueAsString(payloadMap);

            try (LambdaClient lambdaClient = LambdaClient.builder()
                    .region(Region.of(region))
                    .credentialsProvider(AwsCredenciaisResolver.resolver(accessKey, secretKey, sessionToken))
                    .build()) {

                InvokeRequest request = InvokeRequest.builder()
                        .functionName(functionName)
                        .invocationType(InvocationType.EVENT) // Assíncrono (Event-Driven)
                        .payload(SdkBytes.fromUtf8String(payloadJson))
                        .build();

                InvokeResponse response = lambdaClient.invoke(request);
                int statusCode = response.statusCode();
                log.info("[AWS LAMBDA] Invocação de e-mail disparada para '{}' (Status HTTP: {})", destinatario, statusCode);
                return statusCode >= 200 && statusCode < 300;
            }
        } catch (Exception e) {
            log.warn("[AWS LAMBDA] Falha ao invocar Lambda para e-mail ({}). Usando fallback.", e.getMessage());
            return false;
        }
    }
}
