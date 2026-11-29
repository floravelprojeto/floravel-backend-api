package br.com.floravel.floravel.shared.aws;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;

/**
 * Resolve as credenciais AWS usadas por S3 e Lambda.
 *
 * <ul>
 *   <li>Chaves fixas informadas (+ session token opcional): usa-as diretamente.
 *       O session token é necessário para as chaves temporárias do AWS Academy Learner Lab.</li>
 *   <li>Chaves vazias: usa a cadeia padrão do SDK (variáveis de ambiente, ~/.aws, e o
 *       perfil da instância EC2, como a LabInstanceProfile), renovada automaticamente.</li>
 * </ul>
 */
public final class AwsCredenciaisResolver {

    private static volatile AwsCredentialsProvider cadeiaPadrao;

    private AwsCredenciaisResolver() {
    }

    public static AwsCredentialsProvider resolver(String accessKey, String secretKey, String sessionToken) {
        if (!isBlank(accessKey) && !isBlank(secretKey)) {
            if (!isBlank(sessionToken)) {
                return StaticCredentialsProvider.create(
                        AwsSessionCredentials.create(accessKey.trim(), secretKey.trim(), sessionToken.trim()));
            }
            return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey.trim(), secretKey.trim()));
        }
        return cadeiaPadrao();
    }

    public static boolean usaChavesFixas(String accessKey, String secretKey) {
        return !isBlank(accessKey) && !isBlank(secretKey);
    }

    private static AwsCredentialsProvider cadeiaPadrao() {
        AwsCredentialsProvider local = cadeiaPadrao;
        if (local == null) {
            synchronized (AwsCredenciaisResolver.class) {
                local = cadeiaPadrao;
                if (local == null) {
                    local = DefaultCredentialsProvider.builder().build();
                    cadeiaPadrao = local;
                }
            }
        }
        return local;
    }

    private static boolean isBlank(String val) {
        return val == null || val.trim().isEmpty();
    }
}
