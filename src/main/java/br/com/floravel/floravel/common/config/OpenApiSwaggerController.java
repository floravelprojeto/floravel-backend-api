package br.com.floravel.floravel.common.config;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class OpenApiSwaggerController {

    @GetMapping(value = {"/swagger-ui.html", "/swagger-ui/index.html"}, produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> swaggerUiHtml() {
        String html = """
                <!DOCTYPE html>
                <html lang="pt-BR">
                <head>
                  <meta charset="UTF-8">
                  <title>Florável API — Documentação Swagger / OpenAPI 3.0</title>
                  <link rel="stylesheet" href="https://unpkg.com/swagger-ui-dist@5.17.14/swagger-ui.css" />
                  <style>
                    body { margin: 0; background: #faf8f4; }
                    .topbar { background-color: #294D33 !important; }
                  </style>
                </head>
                <body>
                  <div id="swagger-ui"></div>
                  <script src="https://unpkg.com/swagger-ui-dist@5.17.14/swagger-ui-bundle.js"></script>
                  <script src="https://unpkg.com/swagger-ui-dist@5.17.14/swagger-ui-standalone-preset.js"></script>
                  <script>
                    window.onload = function() {
                      window.ui = SwaggerUIBundle({
                        url: "/v3/api-docs",
                        dom_id: '#swagger-ui',
                        deepLinking: true,
                        presets: [
                          SwaggerUIBundle.presets.apis,
                          SwaggerUIStandalonePreset
                        ],
                        layout: "StandaloneLayout"
                      });
                    };
                  </script>
                </body>
                </html>
                """;
        return ResponseEntity.ok(html);
    }

    @GetMapping(value = "/v3/api-docs", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> openApiSpec() {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("openapi", "3.0.3");
        spec.put("info", Map.of(
                "title", "Florável & Florável Corporate — REST API",
                "version", "1.0.0-MVP",
                "description", "API oficial da plataforma Florável (B2C Mães & Psicólogas + B2B RH Corporativo). Arquitetura Package by Domain, Diretriz Zero Prontuário (CFP/LGPD), Desacoplamento de Menores (13 a 17 anos - ECA Art. 17), Protocolo de Crise EPDS #10, Disjuntor de Sala Ao Vivo, Split de Pagamento Sem Bitributação e K-Anonimato (K >= 5).",
                "contact", Map.of("name", "Equipe de Engenharia Florável", "email", "acolhimento@floravel.com.br")
        ));

        spec.put("tags", List.of(
                Map.of("name", "1. Autenticação & OTP", "description", "Login BCrypt e verificação de e-mail com código de 6 dígitos"),
                Map.of("name", "2. Mães & Responsáveis Legais (ECA/LGPD)", "description", "Cadastro materno (13 a 80 anos) e tabela desacoplada responsaveis_legais para menores (13 a 17 anos)"),
                Map.of("name", "3. Psicólogas (Zero Prontuário CFP)", "description", "Credenciamento com validação de CRP único e listagem para a Rede de Apoio"),
                Map.of("name", "4. Triagem EPDS & Protocolo de Crise #10", "description", "Escala de Depressão Pós-Parto de Edimburgo com gatilho emergencial na Questão #10"),
                Map.of("name", "5. Rodas de Conversa & Sala Ao Vivo", "description", "Inscrição em rodas temáticas e sincronização efêmera em memória para chamadas ao vivo"),
                Map.of("name", "6. Moderação & Disjuntor de Sala", "description", "Canal de denúncias, Velocity Checks (7/30 dias), Disjuntor de Sala (>= 3 em 2 min) e Matchmaking Seguro"),
                Map.of("name", "7. Engenharia Financeira & Split", "description", "Webhook idempotente, Split de Pagamento ético (R$ 15-20 / R$ 80) sem bitributação e regra de estorno (2h)"),
                Map.of("name", "8. RH Corporativo B2B & K-Anonimato", "description", "Emissão de convites com portabilidade, Muralha de Fogo LGPD e relatório com K-Anonimato (K >= 5)"),
                Map.of("name", "9. Feedbacks & Healthcheck AWS", "description", "Avaliações pós-reunião com texto opcional, anonimização automática e monitoramento de saúde AWS"),
                Map.of("name", "10. Validação Governamental & Salvaguarda ECA", "description", "Consulta cruzada CPF/Data/Sexo (Receita Federal/Serpro/Gov.br), anti-fraude de idade e sinalização clínica de menor")
        ));

        Map<String, Object> paths = new LinkedHashMap<>();

        paths.put("/api/auth/login", Map.of(
                "post", endpoint("1. Autenticação & OTP", "Autenticar usuário por e-mail e senha (BCrypt)",
                        Map.of("email", "mariana.silva@email.com", "senha", "floravel123"))
        ));
        paths.put("/api/auth/confirmar-email", Map.of(
                "post", endpoint("1. Autenticação & OTP", "Confirmar e-mail com código OTP de 6 dígitos",
                        Map.of("email", "mariana.silva@email.com", "codigo", "123456"))
        ));
        paths.put("/api/auth/reenviar-codigo", Map.of(
                "post", endpoint("1. Autenticação & OTP", "Reenviar código OTP de 6 dígitos para o e-mail",
                        Map.of("email", "mariana.silva@email.com"))
        ));

        paths.put("/api/maes", Map.of(
                "post", endpoint("2. Mães & Responsáveis Legais (ECA/LGPD)", "Cadastrar mãe (13 a 80 anos; exige responsável legal se < 18 anos)",
                        Map.of("nome", "Mariana Silva", "email", "mariana.silva@email.com", "senha", "floravel123", "dataNascimento", "1996-05-20")),
                "get", getEndpoint("2. Mães & Responsáveis Legais (ECA/LGPD)", "Listar todas as mães cadastradas")
        ));
        paths.put("/api/maes/{id}", Map.of(
                "get", getEndpoint("2. Mães & Responsáveis Legais (ECA/LGPD)", "Buscar mãe por ID UUID")
        ));
        paths.put("/api/maes/email/{email}", Map.of(
                "get", getEndpoint("2. Mães & Responsáveis Legais (ECA/LGPD)", "Buscar perfil da mãe por e-mail")
        ));

        paths.put("/api/psicologos", Map.of(
                "post", endpoint("3. Psicólogas (Zero Prontuário CFP)", "Credenciar psicóloga com validação de CRP único",
                        Map.of("nome", "Dra. Helena Souza", "email", "helena.souza@floravel.com.br", "senha", "floravel123", "crp", "06/142980", "valorConsulta", 100.00)),
                "get", getEndpoint("3. Psicólogas (Zero Prontuário CFP)", "Listar psicólogas credenciadas para a Rede de Apoio")
        ));
        paths.put("/api/psicologos/{id}", Map.of(
                "get", getEndpoint("3. Psicólogas (Zero Prontuário CFP)", "Buscar perfil de psicóloga por ID")
        ));

        paths.put("/api/triagem/check-in", Map.of(
                "post", endpoint("4. Triagem EPDS & Protocolo de Crise #10", "Registrar check-in da Escala de Edimburgo (Questão #10 > 0 aciona ProtocoloCriseDTO)",
                        Map.of("maeId", "uuid-da-mae", "respostas", List.of(Map.of("numeroQuestao", 1, "valorResposta", 1), Map.of("numeroQuestao", 10, "valorResposta", 0))))
        ));
        paths.put("/api/triagem/mae/{maeId}", Map.of(
                "get", getEndpoint("4. Triagem EPDS & Protocolo de Crise #10", "Obter histórico cronológico de triagens da mãe")
        ));

        paths.put("/api/rodas-de-conversa", Map.of(
                "get", getEndpoint("5. Rodas de Conversa & Sala Ao Vivo", "Listar rodas de conversa com filtros de status e tema")
        ));
        paths.put("/api/rodas-de-conversa/{rodaId}/inscrever", Map.of(
                "post", endpoint("5. Rodas de Conversa & Sala Ao Vivo", "Inscrever mãe na roda (valida limite de vagas e duplicidade)",
                        Map.of("maeId", "uuid-da-mae"))
        ));
        paths.put("/api/sala-ao-vivo/estado", Map.of(
                "get", getEndpoint("5. Rodas de Conversa & Sala Ao Vivo", "Consultar estado efêmero em memória da sala ao vivo (chat e disjuntor)")
        ));

        paths.put("/api/denuncias", Map.of(
                "post", endpoint("6. Moderação & Disjuntor de Sala", "Registrar denúncia segura (aciona Disjuntor de Sala se >= 3 em <= 2 min)",
                        Map.of("denuncianteUsuarioId", "uuid-denunciante", "denunciadoUsuarioId", "uuid-alvo", "salaId", "sala-1", "motivo", "xingamento_ligacao", "oQueFez", "Ofensa durante desabafo", "oQueSentiu", "Insegurança", "bloquearUsuario", true))
        ));

        paths.put("/api/pagamentos/webhook", Map.of(
                "post", endpoint("7. Engenharia Financeira & Split", "Processar webhook idempotente com Split Nativo (R$ 80 psicóloga / R$ 20 Florável)",
                        Map.of("idTransacaoGateway", "pay_asaas_001", "maeId", "uuid-mae", "psicologoId", "uuid-psi", "tipoCobranca", "CONSULTA_AVULSA", "valorTotal", 100.00))
        ));
        paths.put("/api/pagamentos/estorno", Map.of(
                "post", endpoint("7. Engenharia Financeira & Split", "Solicitar estorno (autorizado apenas com antecedência > 2 horas da sessão)",
                        Map.of("idTransacaoGateway", "pay_asaas_001"))
        ));

        paths.put("/api/rh/licencas/convite", Map.of(
                "post", endpoint("8. RH Corporativo B2B & K-Anonimato", "Emitir convite de licença corporativa com token criptografado",
                        Map.of("empresaId", "uuid-empresa", "nomeColaboradora", "Ana Paula", "emailCorporativo", "ana.paula@empresa.com.br", "departamento", "Engenharia"))
        ));
        paths.put("/api/rh/licencas/ativar", Map.of(
                "post", endpoint("8. RH Corporativo B2B & K-Anonimato", "Ativar licença corporativa com portabilidade para conta pessoal da mãe",
                        Map.of("tokenConvite", "FLR-B2B-TOKEN", "maeId", "uuid-mae-pessoal"))
        ));
        paths.put("/api/rh/empresas/{empresaId}/relatorio-k-anonimato", Map.of(
                "get", getEndpoint("8. RH Corporativo B2B & K-Anonimato", "Gerar relatório agregado B2B aplicando K-Anonimato (K >= 5) e Muralha de Fogo LGPD")
        ));

        paths.put("/api/feedbacks/reuniao", Map.of(
                "post", endpoint("9. Feedbacks & Healthcheck AWS", "Registrar avaliação pós-reunião (texto opcional; estrelas 1 a 5)",
                        Map.of("salaId", "uuid-sala", "usuarioId", "uuid-usuario", "notaSatisfacao", 5, "atendeuExpectativa", "sim", "oQueAchouTexto", "Acolhimento incrível"))
        ));
        paths.put("/api/health", Map.of(
                "get", getEndpoint("9. Feedbacks & Healthcheck AWS", "Healthcheck AWS (RDS / App Runner / Load Balancer) e políticas ativas")
        ));

        paths.put("/api/governo/validar-identidade", Map.of(
                "post", endpoint("10. Validação Governamental & Salvaguarda ECA",
                        "Validar CPF, data de nascimento (anti-fraude de idade) e sexo civil (proteção Espaço Seguro) junto ao provedor governamental",
                        Map.of("cpf", "39053344705", "dataNascimentoInformada", "1996-05-20", "nomeInformado", "Mariana Silva"))
        ));
        paths.put("/api/governo/status-integracao", Map.of(
                "get", getEndpoint("10. Validação Governamental & Salvaguarda ECA",
                        "Consultar status do provedor governamental ativo (SIMULADO vs SERPRO_DATAVALID_LIVE) e CPFs de homologação")
        ));
        paths.put("/api/maes/{id}/sinalizar-menor", Map.of(
                "patch", endpoint("10. Validação Governamental & Salvaguarda ECA",
                        "Sinalizar clinicamente mãe adolescente identificada em atendimento pela psicóloga (ativa proteção ECA Art. 17)",
                        Map.of("responsavelNome", "Maria Mendes", "responsavelTelefone", "(11) 99999-0000", "responsavelParentesco", "Mãe"))
        ));

        spec.put("paths", paths);
        return ResponseEntity.ok(spec);
    }

    private Map<String, Object> endpoint(String tag, String summary, Map<String, Object> examplePayload) {
        return Map.of(
                "tags", List.of(tag),
                "summary", summary,
                "requestBody", Map.of(
                        "required", true,
                        "content", Map.of("application/json", Map.of("example", examplePayload))
                ),
                "responses", Map.of(
                        "200", Map.of("description", "Operação processada com sucesso"),
                        "201", Map.of("description", "Recurso criado com sucesso"),
                        "422", Map.of("description", "Violação de Regra de Negócio (RFC 7807)")
                )
        );
    }

    private Map<String, Object> getEndpoint(String tag, String summary) {
        return Map.of(
                "tags", List.of(tag),
                "summary", summary,
                "responses", Map.of(
                        "200", Map.of("description", "Consulta realizada com sucesso")
                )
        );
    }
}
