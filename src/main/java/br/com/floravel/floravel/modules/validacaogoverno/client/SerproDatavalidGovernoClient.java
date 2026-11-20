package br.com.floravel.floravel.modules.validacaogoverno.client;

import br.com.floravel.floravel.shared.util.CpfUtil;

import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.modules.validacaogoverno.dto.DadosCidadaoGovernoDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import java.util.Map;

/**
 * Adaptador oficial para API governamental real (Serpro Datavalid / Receita Federal / Gov.br).
 * Ativado quando 'floravel.governo.provider=SERPRO' com URL e Token Bearer configurados.
 */
@Component
@ConditionalOnProperty(name = "floravel.governo.provider", havingValue = "SERPRO")
public class SerproDatavalidGovernoClient implements GovernoIdentidadeClient {

    private final String apiUrl;
    private final String bearerToken;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient;

    public SerproDatavalidGovernoClient(
            @Value("${floravel.governo.serpro.url:https://gateway.apiserpro.serpro.gov.br/datavalid/v4/pf}") String apiUrl,
            @Value("${floravel.governo.serpro.token:}") String bearerToken
    ) {
        this.apiUrl = apiUrl;
        this.bearerToken = bearerToken;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
    }

    @Override
    public DadosCidadaoGovernoDTO consultarReceitaFederal(String cpfLimpo, LocalDate dataNascimentoInformada, String nomeInformado) {
        if (bearerToken == null || bearerToken.isBlank()) {
            throw new RegraDeNegocioException("Token da API governamental (Serpro/Gov.br) não configurado nas variáveis de ambiente.");
        }

        try {
            Map<String, Object> payload = Map.of(
                    "key", Map.of("cpf", cpfLimpo),
                    "answer", Map.of(
                            "nome", nomeInformado != null ? nomeInformado : "",
                            "data_nascimento", dataNascimentoInformada != null ? dataNascimentoInformada.toString() : ""
                    )
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + bearerToken)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RegraDeNegocioException("Falha ao consultar base governamental (HTTP " + response.statusCode() + ").");
            }

            JsonNode root = objectMapper.readTree(response.body());
            String sexo = root.path("sexo").asText("F").toUpperCase();
            String dataStr = root.path("data_nascimento").asText("");
            LocalDate dataOficial = !dataStr.isBlank() ? LocalDate.parse(dataStr) : dataNascimentoInformada;
            boolean confere = root.has("data_nascimento_disponivel")
                    ? root.path("data_nascimento_disponivel").asBoolean(true)
                    : (dataNascimentoInformada == null || dataNascimentoInformada.equals(dataOficial));

            int idade = dataOficial != null ? Period.between(dataOficial, LocalDate.now()).getYears() : 0;

            return DadosCidadaoGovernoDTO.builder()
                    .cpfMascarado(CpfUtil.mascararLgpd(cpfLimpo))
                    .nomeOficial(root.path("nome").asText(nomeInformado != null ? nomeInformado : "CIDADÃ VERIFICADA"))
                    .dataNascimentoOficial(dataOficial)
                    .sexoRegistrado(sexo)
                    .situacaoCadastral(root.path("situacao_cpf").asText("REGULAR"))
                    .fonteConsulta("API_OFICIAL_SERPRO_GOV_BR")
                    .dataNascimentoConfere(confere)
                    .idadeOficial(idade)
                    .build();
        } catch (RegraDeNegocioException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new RegraDeNegocioException("Erro de comunicação com a API governamental: " + ex.getMessage());
        }
    }

    @Override
    public String getNomeProvedor() {
        return "SERPRO_DATAVALID_LIVE";
    }
}
