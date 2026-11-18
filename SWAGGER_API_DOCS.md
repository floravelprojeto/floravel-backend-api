# Documentação Swagger / OpenAPI 3.0 — Florável Backend API

> **URL Interativa (Swagger UI):** `http://localhost:8080/swagger-ui.html`  
> **Especificação JSON (OpenAPI 3.0.3):** `http://localhost:8080/v3/api-docs`  
> **Healthcheck AWS:** `http://localhost:8080/api/health`

---

## 1. Autenticação & Verificação OTP (`/api/auth`)

| Método | Rota | Descrição | Exemplo de Payload |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Autentica mãe, psicóloga ou gestor RH via BCrypt e retorna `tokenSessao` e `perfilId` | `{"email": "mariana.silva@email.com", "senha": "floravel123"}` |
| `POST` | `/api/auth/confirmar-email` | Valida o código OTP de 6 dígitos enviado por e-mail (expiração de 15 min) | `{"email": "mariana.silva@email.com", "codigo": "123456"}` |
| `POST` | `/api/auth/reenviar-codigo` | Invalida tokens anteriores e dispara novo código OTP de 6 dígitos | `{"email": "mariana.silva@email.com"}` |

---

## 2. Mães & Responsáveis Legais — ECA Art. 17 & LGPD Art. 14 (`/api/maes`)

| Método | Rota | Descrição | Regra de Negócio |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/maes` | Cadastra nova mãe (adulta ou menor de 13 a 17 anos) | Idade entre **13 e 80 anos**. Se `< 18 anos`, exige o objeto `responsavel` e persiste na tabela desacoplada `responsaveis_legais`. |
| `GET` | `/api/maes` | Lista todas as mães cadastradas | Leitura transacional (`readOnly = true`) |
| `GET` | `/api/maes/{id}` | Busca mãe por UUID | Retorna `404` padronizado se não existir |
| `GET` | `/api/maes/email/{email}` | Busca mãe por e-mail normalizado | Usado na recuperação de sessão do aplicativo |
| `PUT` | `/api/maes/{id}` | Atualiza dados cadastrais da mãe | Revalida faixa etária biológica (13–80 anos) |
| `DELETE` | `/api/maes/{id}` | Remove conta e vínculo de responsável legal | Conformidade com direito de exclusão LGPD |

---

## 3. Psicólogas Parceiras — Diretriz Zero Prontuário (`/api/psicologos`)

| Método | Rota | Descrição | Regra de Negócio |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/psicologos` | Credencia nova psicóloga perinatal | Valida unicidade de e-mail e registro **CRP único**. Não armazena prontuários clínicos (CFP). |
| `GET` | `/api/psicologos` | Lista psicólogas disponíveis na Rede de Apoio | Retorna biografia, CRP, foto e valor social |
| `GET` | `/api/psicologos/{id}` | Busca psicóloga por UUID | Retorna detalhes do perfil e selo Zero Prontuário |

---

## 4. Triagem Emocional (EPDS) & Protocolo de Crise #10 (`/api/triagem`)

| Método | Rota | Descrição | Regra de Negócio |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/triagem/check-in` | Calcula risco na Escala de Edimburgo (10 questões) | Se **Questão #10 > 0** (ideação de autoagressão), força `nivelRisco = ALTO`, `alertaUrgente = true` e retorna `ProtocoloCriseDTO` (`tel:188`, Chat Silencioso CVV, `tel:192` e Anjo da Guarda). |
| `GET` | `/api/triagem/mae/{maeId}` | Histórico cronológico de check-ins da mãe | Otimizado pelo índice composto `idx_triagem_mae_data` |

---

## 5. Rodas de Conversa & Sincronização de Sala Ao Vivo (`/api/rodas-de-conversa` & `/api/sala-ao-vivo`)

| Método | Rota | Descrição | Regra de Negócio |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/rodas-de-conversa` | Lista rodas por status e tema | Otimizado por `idx_rodas_status_data` (B-Tree) e `ft_rodas_tema` (`FULLTEXT`) |
| `POST` | `/api/rodas-de-conversa/{id}/inscrever` | Inscreve mãe em roda temática | Valida limite máximo de vagas e impede inscrição duplicada |
| `GET` | `/api/sala-ao-vivo/estado` | Estado efêmero em memória da sala ao vivo | Latência `< 1ms` na RAM (Privacy by Design: chat autodestruído ao encerrar) |
| `POST` | `/api/sala-ao-vivo/mensagens` | Envia mensagem no chat ao vivo entre Mãe e Terapeuta | Sincroniza abas em tempo real |
| `POST` | `/api/sala-ao-vivo/disjuntor` | Aciona isolamento preventivo de mídia na sala ao vivo | Pausa áudio/vídeo da infratora sem derrubar a roda |

---

## 6. Moderação Ativa, Velocity Checks & Disjuntor de Sala (`/api/denuncias`)

| Método | Rota | Descrição | Regra de Negócio |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/denuncias` | Registra denúncia com peso de severidade (1, 3 ou 5) | **Disjuntor de Sala (*Room Circuit Breaker*):** `>= 3` denunciantes na mesma sala em `<= 2 minutos` aciona corte imediato de mídia (para mãe) ou alerta de plantão + pausa segura (para psicóloga). Registra bloqueio cruzado para **Matchmaking Seguro**. |
| `GET` | `/api/denuncias/denunciante/{id}` | Lista denúncias registradas pela usuária | Consulta confidencial |

---

## 7. Engenharia Financeira & Split de Pagamento (`/api/pagamentos`)

| Método | Rota | Descrição | Regra de Negócio |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/pagamentos/webhook` | Recebe webhook do gateway com `X-Webhook-Signature` | **Idempotência rigorosa** via `id_transacao_gateway UNIQUE`. Calcula **Split Ético Sem Bitributação** (R$ 15–20 Florável / R$ 80 subconta da psicóloga). |
| `POST` | `/api/pagamentos/estorno` | Solicita cancelamento e estorno da transação | Autoriza estorno 100% se solicitado com **`> 2 horas`** de antecedência; bloqueia estorno automático se `<= 2 horas` para proteger a agenda da psicóloga. |

---

## 8. RH Corporativo B2B, Muralha de Fogo & K-Anonimato (`/api/rh`)

| Método | Rota | Descrição | Regra de Negócio |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/rh/licencas/convite` | Emite convite B2B para colaboradora | Gera `token_convite` criptografado único (`FLR-B2B-...`) |
| `POST` | `/api/rh/licencas/ativar` | Ativa licença vinculando à conta pessoal da mãe | Garante portabilidade da conta caso a colaboradora deixe a empresa |
| `GET` | `/api/rh/empresas/{id}/relatorio-k-anonimato` | Relatório executivo por departamento | **K-Anonimato ($K \ge 5$):** Setores com `< 5` colaboradoras ativas são ocultados individualmente e agrupados no **Índice Geral da Empresa**. Zero acesso a dados clínicos. |

---

## 9. Feedbacks Pós-Reunião & Infraestrutura AWS (`/api/feedbacks` & `/api/health`)

| Método | Rota | Descrição | Regra de Negócio |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/feedbacks/reuniao` | Avalia encontro com 1 a 5 estrelas | Comentário em texto (`oQueAchouTexto`) é **opcional**; nome é anonimizado automaticamente (`"Mariana S."`). |
| `GET` | `/api/feedbacks/mural` | Lista avaliações públicas anonimizadas | Exibidas no perfil da psicóloga correspondente |
| `GET` | `/api/health` | Healthcheck de produção para AWS | Retorna status `UP` e políticas arquiteturais ativas |

---

## 10. Validação Governamental & Salvaguarda Clínica ECA (`/api/governo` & `/api/maes`)

> **Provedores Suportados:** Modo `SIMULADO` (homologação / Demo Day) ou `SERPRO` (API oficial via variáveis `FLORAVEL_GOVERNO_PROVIDER`, `FLORAVEL_GOVERNO_SERPRO_URL` e `FLORAVEL_GOVERNO_SERPRO_TOKEN`).

| Método | Rota | Descrição | Regra de Negócio |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/governo/validar-identidade` | Consulta cruzada de CPF, data de nascimento e sexo civil | Valida CPF (Módulo 11), impede fraude de menoridade corrigindo a data pela Receita Federal, ativa ECA Art. 17 se `13–17` anos e protege o **Espaço Seguro das Mães** bloqueando `sexo = "M"`. |
| `GET` | `/api/governo/status-integracao` | Retorna o provedor governamental ativo e regras de proteção | Permite verificar dinamicamente se o ambiente está em `SIMULADO_DEMO_DAY` ou `SERPRO_DATAVALID_LIVE`. |
| `PATCH` | `/api/maes/{id}/sinalizar-menor` | Sinalização clínica pela psicóloga durante atendimento | Marca `menor_idade_sinalizada_clinico = true` e `status_salvaguarda = "AGUARDANDO_RESPONSAVEL_ECA"` sem registrar evoluções médicas (Zero Prontuário). |

### CPFs Válidos para Simulação no Demo Day:
* `39053344705` — Mulher adulta aprovada (`sexo: "F"`, 28 anos)
* `14582931065` — Adolescente (`sexo: "F"`, 15 anos): detecta fraude caso tente declarar idade adulta e abre consentimento ECA Art. 17
* `52998224725` — Homem cis (`sexo: "M"`): bloqueado das rodas comunitárias pelo filtro ético de Espaço Seguro
* `28491053093` — Infância (`sexo: "F"`, 11 anos): bloqueia auto-cadastro e exibe Disque 100 / Conselho Tutelar / CRAS
