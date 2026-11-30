<p align="center">
  <img src="https://raw.githubusercontent.com/floravelprojeto/Froravel-Front/main/apps/landing/public/img/fotoheader/logo.png" alt="Logo Florável" height="68" />
  &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;
  <img src="https://raw.githubusercontent.com/floravelprojeto/Froravel-Front/main/docs/logo-proa.png" alt="Logo Instituto PROA" height="68" />
</p>

# 🌸 Florável API — Back-end, Arquitetura & Engenharia de Software

> *“Quando nasce um bebê, todos os olhares se voltam para ele. Mas quem olha para a mãe?”*  
> Núcleo de APIs RESTful, segurança LGPD, mensageria serverless e persistência relacional da plataforma **Florável** — desenvolvida no **Instituto PROA** para o **Demo Day**, unindo acolhimento humano (B2C) e sustentabilidade corporativa ESG (B2B).

---

##  Ecossistema & Portais em Produção

| Portal / Recurso | Domínio Oficial | Repositório / Ambiente |
| :--- | :--- | :--- |
|  **Landing Page & Auth** | [www.floravel.com.br](https://www.floravel.com.br) | [Froravel-Front (`apps/landing`)](https://github.com/floravelprojeto/Froravel-Front) |
|  **Espaço da Mãe (PWA)** | [mae.floravel.com.br](https://mae.floravel.com.br) | [Froravel-Front (`apps/mae`)](https://github.com/floravelprojeto/Froravel-Front) |
|  **Portal do Terapeuta (CRP)** | [psicologo.floravel.com.br](https://psicologo.floravel.com.br) | [Froravel-Front (`apps/psicologo`)](https://github.com/floravelprojeto/Froravel-Front) |
|  **Dashboard RH (B2B ESG)** | [rh.floravel.com.br](https://rh.floravel.com.br) | [Froravel-Front (`apps/rh`)](https://github.com/floravelprojeto/Froravel-Front) |
|  **API REST (Produção)** | Hospedada na **AWS EC2** *(via Proxy HTTPS Vercel)* | Ubuntu + `systemd` |
|  **Swagger / OpenAPI** | `/swagger-ui.html` · `/v3/api-docs` | Documentação interativa da API |
|  **Canais Oficiais** | [Linktree](https://linktr.ee/floraveloficial) · [Instagram](https://www.instagram.com/floravel_oficial/) · [LinkedIn](https://www.linkedin.com/company/flor%C3%A1vel/) | Comunidade & Dossiê |

---

##  O Problema, Objetivo & Os 3 Pilares

Na gestação e no puerpério, **todos olham para o bebê, mas quase ninguém olha para a mãe**. Por trás dos sorrisos esperados pela sociedade, milhares de mulheres enfrentam solidão, culpa, exaustão e depressão pós-parto em silêncio — muitas vezes sem rede de apoio e sem condições financeiras para buscar terapia.

Em uma das entrevistas com nossa persona, ouvimos um relato que resume essa invisibilidade: **ela procurou o hospital diversas vezes passando mal, mas em todas ouvia a mesma resposta automática de que “era apenas da gravidez”. Somente na terceira ida descobriu que estava com COVID-19.**

Para validar essa dor em campo no **Instituto PROA**:
* ** 150 respostas de mães:** ouvimos e pesquisamos com mães reais sobre falta de escuta, medo de julgamento e dificuldade de acesso a cuidado psicológico.
* ** Entrevistas com psicólogos(as):** validamos o rigor ético do **CFP** (Resoluções nº 010/2005 e 011/2018), a triagem clínica pela **Escala de Edimburgo (EPDS)** e o sigilo absoluto de prontuário.

###  Objetivo & 3 Pilares
Devolver voz, cuidado e pertencimento à mãe por meio de uma infraestrutura segura que conecta mães a psicólogas verificadas pelo CRP e viabiliza impacto social via **Florável Corporate (B2B/ESG)**:

* ** Acolher:** Espaço seguro de escuta, conteúdos curados, canal de denúncias e cartas corporativas para o RH.
* ** Perceber:** Diário emocional, acompanhamento longitudinal e triagem **EPDS** determinística com rota imediata para **CVV 188 / SAMU 192** em risco elevado.
* ** Conectar:** Rodas de conversa temáticas (com chat em tempo real), comunidade solidária, **Clube de Flores** e conexão direta com psicólogas com CRP ativo.

---

##  Stack Tecnológica

**Back-end (API & Domínio)**  
<img src="https://img.shields.io/badge/Java_21_LTS-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 21" /> <img src="https://img.shields.io/badge/Spring_Boot_4.1.2-6DB33F?style=flat-square&logo=spring-boot&logoColor=white" alt="Spring Boot 4.1.2" /> <img src="https://img.shields.io/badge/Spring_WebMVC-6DB33F?style=flat-square&logo=spring&logoColor=white" alt="Spring WebMVC" /> <img src="https://img.shields.io/badge/Spring_Data_JPA-6DB33F?style=flat-square&logo=spring&logoColor=white" alt="Spring Data JPA" /> <img src="https://img.shields.io/badge/Bean_Validation-6DB33F?style=flat-square&logo=spring&logoColor=white" alt="Bean Validation" /> <img src="https://img.shields.io/badge/Brevo_SMTP_Relay-0B996E?style=flat-square&logo=brevo&logoColor=white" alt="Brevo SMTP" />

**Segurança & Autenticação**  
<img src="https://img.shields.io/badge/Spring_Security_Crypto_(BCrypt)-6DB33F?style=flat-square&logo=springsecurity&logoColor=white" alt="BCrypt" /> <img src="https://img.shields.io/badge/JWT_HS256-000000?style=flat-square&logo=jsonwebtokens&logoColor=white" alt="JWT HS256" /> <img src="https://img.shields.io/badge/AES--256--GCM-1F3A27?style=flat-square&logo=letsencrypt&logoColor=white" alt="AES-256-GCM" /> <img src="https://img.shields.io/badge/Google_OAuth_2.0-4285F4?style=flat-square&logo=google&logoColor=white" alt="Google OAuth" />

**Banco de Dados**  
<img src="https://img.shields.io/badge/MySQL_8.0_(Produção)-4479A1?style=flat-square&logo=mysql&logoColor=white" alt="MySQL 8.0" /> <img src="https://img.shields.io/badge/H2_In--Memory_(Testes)-004880?style=flat-square&logo=databricks&logoColor=white" alt="H2" />

**Cloud & Serverless (AWS)**  
<img src="https://img.shields.io/badge/AWS_EC2-FF9900?style=flat-square&logo=amazonec2&logoColor=white" alt="AWS EC2" /> <img src="https://img.shields.io/badge/AWS_S3-569A31?style=flat-square&logo=amazons3&logoColor=white" alt="AWS S3" /> <img src="https://img.shields.io/badge/AWS_Lambda_(Python_%2F_Node)-FF9900?style=flat-square&logo=awslambda&logoColor=white" alt="AWS Lambda" /> <img src="https://img.shields.io/badge/CloudWatch-FF4F8B?style=flat-square&logo=amazoncloudwatch&logoColor=white" alt="CloudWatch" />

**DevOps, Infraestrutura & CI/CD**  
<img src="https://img.shields.io/badge/Ubuntu_Linux-E95420?style=flat-square&logo=ubuntu&logoColor=white" alt="Ubuntu" /> <img src="https://img.shields.io/badge/systemd-222222?style=flat-square&logo=linux&logoColor=white" alt="systemd" /> <img src="https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white" alt="Docker" /> <img src="https://img.shields.io/badge/GitHub_Actions-2088FF?style=flat-square&logo=githubactions&logoColor=white" alt="GitHub Actions" /> <img src="https://img.shields.io/badge/Maven_Wrapper-C71A36?style=flat-square&logo=apachemaven&logoColor=white" alt="Maven" />

**Versionamento & Qualidade**  
<img src="https://img.shields.io/badge/Git-F05032?style=flat-square&logo=git&logoColor=white" alt="Git" /> <img src="https://img.shields.io/badge/GitHub-181717?style=flat-square&logo=github&logoColor=white" alt="GitHub" /> <img src="https://img.shields.io/badge/Pre--Commit_Anti--Segredos-B91C1C?style=flat-square&logo=git&logoColor=white" alt="Pre-Commit" /> <img src="https://img.shields.io/badge/JUnit_5_%2B_MockMvc-25A162?style=flat-square&logo=junit5&logoColor=white" alt="JUnit 5" />

---

##  Arquitetura & System Design

O back-end foi projetado como um **Monólito Modular Orientado a Domínios (*Domain-Modular Monolith*)** — escolha intencional de System Design para garantir baixa latência transacional, deploy único previsível em EC2, isolamento claro entre contextos delimitados (*Bounded Contexts*) e facilidade de extração futura para microsserviços caso algum módulo (ex.: `triagem` ou `reuniao`) escale de forma independente.

```mermaid
flowchart TB
    subgraph Edge["Borda & Clientes (HTTPS)"]
        FE["4 Portais Vercel (*.floravel.com.br)\nProxy /api-backend/*"]
    end

    subgraph Security["Camada de Segurança & Transporte"]
        CORS["CorsConfig\n(allowedOriginPatterns)"]
        JWT["JwtAuthInterceptor\n(HS256 + RBAC + Anti-IDOR)"]
        GEX["GlobalExceptionHandler\n(RFC-like JSON, sem stacktrace em prod)"]
    end

    subgraph Modules["Núcleo Modular Spring Boot 4.1.2 (Java 21)"]
        M_AUTH["auth / usuario\nBCrypt, OTP E-mail, Google OAuth"]
        M_CARE["mae / psicologo / agendamento\nPerfis, CRP, Agenda, Flores"]
        M_CLIN["triagem / onboarding / reuniao\nEPDS, ECA Art. 17, SSE Live"]
        M_CORP["rh / pagamento\nLicenças B2B, K-Anonimato, Cartas RH"]
        M_SAFE["denuncia / feedback / rodaconversa / storage"]
    end

    subgraph DataCloud["Persistência & Cloud AWS"]
        DB[("MySQL 8.0\n+ AES-256-GCM em repouso")]
        S3["AWS S3\n(Upload de Avatares/Mídias)"]
        LAMBDA["AWS Lambda\n(Dispatcher Assíncrono de E-mail)"]
        SMTP["Brevo SMTP Relay\n(TLS 587)"]
    end

    FE --> CORS --> JWT --> Modules
    Modules --> GEX
    Modules --> DB
    M_SAFE --> S3
    M_AUTH --> LAMBDA --> SMTP
    M_AUTH -.->|"Fallback direto"| SMTP
```

### Decisões de System Design
1. **Autenticação Stateless + RBAC + Proteção Anti-IDOR (`JwtAuthInterceptor`):**
   * Tokens **JWT HS256** assinados via HMAC-SHA256 (`JwtService`) carregam `usuarioId`, `perfilId`, `role` (`MAE`, `PSICOLOGO`, `RH`) e expiração configurável.
   * O `JwtAuthInterceptor` valida o `Bearer` token antes dos controllers e aplica **regras anti-IDOR** em rotas sensíveis (ex.: uma mãe só acessa/edita o próprio perfil e o próprio saldo de flores; uma psicóloga só edita o próprio perfil/agenda; rotas `/api/rh/**` exigem papel `RH` + validação de posse da `empresaId`, exceto ativação de convite).
2. **Firewall LGPD & K-Anonimato ($K \ge 5$) no B2B (`RhCorporativoService`):**
   * A entidade `Mae` **não** armazena `empresaId` diretamente — o vínculo corporativo fica em `LicencaColaboradora`, preservando a **portabilidade da conta** caso a colaboradora deixe a empresa.
   * O `LicencaResponseDTO` omite `maeId` para o RH, e o relatório corporativo (`GET /api/rh/empresas/{empresaId}/relatorio-k-anonimato`) agrupa automaticamente departamentos com menos de **5 colaboradoras ativas ($K < 5$)** para impedir reidentificação estatística.
3. **Criptografia em Repouso & Minimização de Dados:**
   * Senhas com hash **BCrypt** (`spring-security-crypto`).
   * Atributos sensíveis criptografados em banco via **`AesGcmAttributeConverter` (AES-256-GCM)** com IV aleatório por registro.
   * **Minimização de CPF:** salvo apenas em formato mascarado (`cpf_mascarado`) + hash determinístico (`cpf_hash`) para unicidade sem exposição do número completo.
4. **Comunicação em Tempo Real & Desacoplamento Serverless:**
   * **Sala de Acolhimento ao Vivo (`SalaAoVivoController`):** eventos em tempo real com **Server-Sent Events (SSE)**.
   * **Mensageria Assíncrona:** disparo de e-mails transacionais (confirmação de e-mail, recuperação de senha, boas-vindas) via **AWS Lambda** (`AwsLambdaEmailDispatcher`) com fallback direto para **Brevo SMTP** (`spring-boot-starter-mail`).

---

##  Engenharia de Software & Aplicação de IA

### Práticas de Engenharia de Software
* **Arquitetura Modular por Domínio (`modules/*`):** 15 módulos isolados com separação explícita entre `controller`, `service`, `repository`, `model` e `dto`, além de utilitários transversais em `shared/` (`aws`, `config`, `exception`, `persistence`, `security`, `util`, `web`).
* **Tratamento Centralizado de Erros (`GlobalExceptionHandler`):** respostas JSON padronizadas com mapa de erros de `Bean Validation` (`@Valid`), ocultando stacktraces e mensagens internas quando `SPRING_PROFILES_ACTIVE=prod`.
* **Consistência Transacional (`@Transactional`):** operações críticas (ativação de licença corporativa, resgate de flores com débito de saldo e geração de voucher único `FLR-XXXXXX`, envio de cartas ao RH) executadas atomicamente.
* **Qualidade & Automação:**
  * **87 testes automatizados** (`JUnit 5` + `Spring MockMvc` + `H2`) cobrindo autenticação, anti-IDOR, validação governamental, K-anonimato, agendamentos, triagem e fluxo corporativo.
  * **CI via GitHub Actions** (`.github/workflows/ci.yml`) + **Hook `pre-commit` anti-segredos** (`.githooks/pre-commit`) bloqueando chaves AWS, Brevo, Google e JWT antes do commit.

###  Aplicação de Inteligência Artificial & Ética Clínica
Na Florável, a IA foi aplicada com **fronteira ética rigorosa**:
1. **Zero "Robô Terapeuta" em Produção (Decisão Clínica & CFP):**
   * Por exigência ética validada com psicólogas e alinhada ao CFP, **nenhum chatbot generativo realiza atendimento psicológico ou diagnóstico**.
   * A triagem perinatal (**Escala de Edimburgo — EPDS**, em `modules/triagem`) é **100% determinística e auditável**, calculando pontuação clínica exata, sinalizando risco elevado e acionando rotas imediatas de proteção (**CVV 188**, **SAMU 192** e salvaguarda **ECA Art. 17** para menores de idade).
2. **IA na Engenharia, Design & Garantia de Qualidade (SDLC):**
   * Uso estruturado de agentes de IA (Antigravity / Claude) em *pair engineering* para revisão arquitetural, auditoria de vulnerabilidades (IDOR, XSS, exposição de credenciais), geração de suítes de testes (`JUnit 5` e `Vitest`), otimização de queries/índices JPA e padronização do Design System entre os 4 portais.

---

##  Como foi Construído o Banco de Dados

O schema relacional foi modelado com **JPA / Hibernate** (`Spring Data JPA`) utilizando chaves primárias **UUID v4 (`CHAR/VARCHAR(36)`)** para evitar enumeração sequencial de IDs na URL, **índices compostos** nas rotas de maior cardinalidade e suporte dual: **MySQL 8.0** em produção (AWS EC2) e **H2 em memória** para execução rápida e isolada dos 87 testes automatizados.

```mermaid
erDiagram
    usuarios ||--o| maes : "perfil mãe"
    usuarios ||--o| psicologos : "perfil CRP"
    maes ||--o{ resgates_flores : "troca saldo"
    maes ||--o{ respostas_edimburgo : "triagem EPDS"
    maes ||--o{ onboarding_mae : "preferências"
    maes ||--o| responsaveis_legais : "ECA Art. 17"
    maes ||--o{ agendamentos : "solicita"
    psicologos ||--o{ agendamentos : "atende"
    agendamentos ||--o| salas_reuniao : "gera sala"
    maes |o--o{ licencas_colaboradoras : "ativa convite (opcional)"
    maes |o--o{ cartas_rh : "envia carta (opcional)"
    empresas ||--o{ licencas_colaboradoras : "emite licenças"
    empresas ||--o{ cartas_rh : "recebe cartas"
    usuarios }o--o| empresas : "somente gestor RH"
```

> **Cadastro B2C independente & Firewall LGPD:** Uma mãe pode se cadastrar e usar toda a plataforma **sem vínculo com nenhuma empresa** (a relação com `licencas_colaboradoras` e `cartas_rh` é `0..N`, totalmente opcional). Além disso, **empresas não têm acesso às mães nem a dados clínicos individuais** — o RH visualiza apenas licenças emitidas e indicadores agregados com K-Anonimato ($K \ge 5$).

### Principais Tabelas do Domínio
* **Identidade & Segurança:** `usuarios`, `tokens_confirmacao_email`, `tokens_recuperacao_senha`
* **Perfis & Salvaguarda:** `maes` *(inclui `saldo_flores`, `cpf_mascarado`, `cpf_hash`, `status_salvaguarda`)*, `psicologos` *(CRP, especialidades, selos)*, `responsaveis_legais` *(ECA Art. 17)*
* **Jornada Clínica & Comunidade:** `respostas_edimburgo`, `onboarding_mae`, `agendamentos`, `salas_reuniao`, `rodas_conversa`, `participantes_roda`, `feedbacks_plataforma`, `feedbacks_reuniao`, `denuncias`
* **Gamificação & Ecossistema B2B (ESG):** `resgates_flores` *(vouchers `FLR-XXXXXX`)*, `empresas`, `licencas_colaboradoras` *(tokens `FLR-B2B-*`)*, `cartas_rh` *(solicitações de acolhimento no trabalho enviadas pelas mães corporativas ao RH)*

---

##  Estrutura de Pastas do Back-end

```text
Floravel/
├── src/main/java/br/com/floravel/floravel/
│   ├── FloravelApplication.java
│   ├── modules/
│   │   ├── agendamento/        # Agendamentos entre mães e psicólogas
│   │   ├── auth/               # Login, JWT, OTP por e-mail, recuperação de senha, Google OAuth
│   │   ├── denuncia/           # Canal de denúncias e moderação
│   │   ├── feedback/           # Feedbacks de plataforma e sessões
│   │   ├── mae/                # Perfil da mãe + FloresController (/flores, /ganhar, /resgatar)
│   │   ├── onboarding/         # Questionário inicial de acolhimento
│   │   ├── pagamento/          # Fluxos de pagamento / planos
│   │   ├── psicologo/          # Perfil CRP, agenda e reconhecimento clínico
│   │   ├── reuniao/            # Salas ao vivo e eventos SSE
│   │   ├── rh/                 # Empresas, Licenças B2B, K-Anonimato e Cartas das Mães (CartaRhController)
│   │   ├── rodaconversa/       # Rodas temáticas comunitárias
│   │   ├── storage/            # Integração de upload para AWS S3
│   │   ├── triagem/            # Escala de Edimburgo (EPDS) e alertas clínicos
│   │   ├── usuario/            # Conta base, /api/usuarios/me e papéis
│   │   └── validacaogoverno/   # Validação cadastral / salvaguarda
│   └── shared/
│       ├── aws/                # Clientes S3 e dispatcher Lambda
│       ├── config/             # CorsConfig, WebConfig, Seeders
│       ├── exception/          # GlobalExceptionHandler
│       ├── persistence/        # AesGcmAttributeConverter (AES-256-GCM)
│       ├── security/           # JwtService, JwtAuthInterceptor (RBAC + Anti-IDOR)
│       └── web/                # HealthCheck e OpenApiSwaggerController
├── src/main/resources/
│   ├── application.properties
│   └── application-prod.properties
├── aws/lambda/                 # Worker Python (SMTP)
├── aws-lambda/notificador-floravel/  # Worker Node.js (Brevo API)
├── Dockerfile
└── pom.xml
```

---

##  Como Executar Localmente & Testes

### Pré-requisitos
* **JDK 21** (Maven Wrapper `./mvnw` já incluso no repositório)
* **MySQL 8.0** *(opcional em dev se configurar H2, obrigatório para ambiente completo)*

```bash
# 1. Configure as variáveis de ambiente no sistema (SPRING_DATASOURCE_*, FLORAVEL_JWT_SECRET, etc.)

# 2. Executar a suíte completa de testes automatizados (87 testes JUnit 5 + H2)
./mvnw test

# 3. Subir a API em desenvolvimento (http://localhost:8080)
./mvnw spring-boot:run

# 4. Gerar o artefato de produção (.jar)
./mvnw package -DskipTests
```

---

##  Equipe Florável

<table align="center">
  <tr>
    <td align="center" width="200">
      <img src="./docs/equipe/daniel.jpg" width="115" height="115" alt="Daniel Expedito" /><br />
      <strong>Daniel Expedito</strong><br />
      <sub>Desenvolvedor / IA</sub><br />
      <a href="https://www.linkedin.com/in/daniel-expedito/">LinkedIn</a>
    </td>
    <td align="center" width="200">
      <img src="./docs/equipe/luiz.jpg" width="115" height="115" alt="Luiz Gonzaga" /><br />
      <strong>Luiz Gonzaga</strong><br />
      <sub>Desenvolvedor / UX &amp; UI</sub><br />
      <a href="https://www.linkedin.com/in/luiz-filho-dev/">LinkedIn</a>
    </td>
    <td align="center" width="200">
      <img src="./docs/equipe/maria.jpg" width="115" height="115" alt="Maria Rene" /><br />
      <strong>Maria Rene</strong><br />
      <sub>Desenvolvedora & Marketing </sub><br />
      <a href="https://www.linkedin.com/in/mariaborda">LinkedIn</a>
    </td>
    <td align="center" width="200">
      <img src="./docs/equipe/gabriela.jpg" width="115" height="115" alt="Gabriela Glicelio" /><br />
      <strong>Gabriela Glicelio</strong><br />
      <sub>Documentarista &amp; Financeiro</sub><br />
      <a href="https://www.linkedin.com/in/gabriela-glicerio">LinkedIn</a>
    </td>
  </tr>
  <tr>
    <td align="center" width="200">
      <img src="./docs/equipe/adrielly.jpg" width="115" height="115" alt="Adrielly Soares" /><br />
      <strong>Adrielly Soares</strong><br />
      <sub>Product Owner (P.O.)</sub><br />
      <a href="https://www.linkedin.com/in/adrielly-soares/">LinkedIn</a>
    </td>
    <td align="center" width="200">
      <img src="./docs/equipe/gustavo.jpg" width="115" height="115" alt="Gustavo Kazuhiro" /><br />
      <strong>Gustavo Kazuhiro &amp; Marketing</strong><br />
      <sub>Desenvolvedor</sub><br />
      <a href="https://www.linkedin.com/in/gustavoaragaki">LinkedIn</a>
    </td>
    <td align="center" width="200">
      <img src="./docs/equipe/victor.png" width="115" height="115" alt="Victor" /><br />
      <strong>Victor</strong><br />
      <sub>Scrum Master &amp; Dados</sub><br/>
      <a href="https://www.linkedin.com/in/vitelasmarques/">LinkedIn</a>
    </td>
    <td align="center" width="200">
      <img src="./docs/equipe/gabriel.jpg" width="115" height="115" alt="Gabriel" /><br />
      <strong>Gabriel &amp; Vendas</strong><br />
      <sub>Desenvolvedor</sub><br />
      <a href="https://www.linkedin.com/in/gabrielazevedo02/">LinkedIn</a>
    </td>
  </tr>
</table>

---

##  Agradecimentos

Mais do que um projeto de tecnologia, o **Florável** marcou um dos momentos mais especiais da nossa trajetória no **Instituto PROA**. Cada linha de código, cada arquitetura desenhada e cada entrevista carrega histórias reais, superação e muita amizade.

### À Nossa Equipe & À Turma 5 (Equipe 5)
* **Aos 8 integrantes da Florável:** **Daniel Expedito**, **Luiz Gonzaga**, **Maria Rene**, **Gabriela Glicelio**, **Adrielly Soares**, **Gustavo Kazuhiro**, **Victor** e **Gabriel** — obrigado por nunca soltarem a mão um do outro nos momentos de pressão, por transformarem noites cansativas em aprendizado e por acreditarem desde o primeiro dia que podíamos criar algo com propósito real.
* **À Equipe 5 e às demais equipes da Turma 5 de Java:** nosso carinho e gratidão imensa a todos os colegas que dividiram essa caminhada com a gente. Obrigado por cada ensinamento compartilhado, pelas trocas entre equipes, pelas dicas nos momentos em que o código travava e, acima de tudo, por tornarem o nosso ambiente muito mais leve, acolhedor e divertido todos os dias.

### Aos Professores que Fizeram Parte dessa História
* **Gabriel Augusto** — *(Professor da Turma 5 de Java)* — foi quem passou mais tempo ao nosso lado nessa jornada. Obrigado de coração por cada ensinamento, por cada dica que nos destravou e por dedicar tanto do seu tempo e paciência para nos ver crescer como profissionais e como pessoas.
* **Débora** — obrigado por acreditar no nosso projeto, por toda a ajuda na construção do **pitch** e por tornar possível as **aulas de AWS** para as turmas do PROA, que foram decisivas para colocarmos o Florável na nuvem.
* **Aurora** *(Professora de Comunicação)* — obrigado pelas aulas de português, pelo cuidado com os nossos currículos e por nos ensinar a comunicar nossa história e nosso pitch com confiança e verdade.
* **Cláudia** *(Professora de Projeto)* — obrigado pela forma humana e organizada como conduziu toda a sequência do projeto até o resultado final e a grande apresentação do **Demo Day**.
* **Bigode** *(Mentor)* — obrigado pelas diversas calls e dicas que foram extremamente importante para a construção do projeto e forma como moldamos ele.
* **Vanessa** *(Mentora)* — agradecemos pelo tempo, dedicação e atenção em cada mentoria. Seus feedbacks, orientações e sua visão foram essenciais

> *Levaremos o aprendizado, os laços construídos e o orgulho de ter vivido essa jornada no **Instituto PROA** para toda a vida.* 🌸💚
