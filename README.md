# 🌸 Florável — Backend API (Modular Monolith)

API REST em **Java 21** e **Spring Boot** para a plataforma **Florável**, estruturada no padrão **Modular Monolith (Package-by-Feature + Separação Limpa por Camadas)**.

---

## 🏛️ Arquitetura do Projeto (`br.com.floravel.floravel`)

O código é dividido entre **Módulos de Domínio (`modules/`)** independentes e uma **Camada Transversal (`shared/`)**:

```text
br.com.floravel.floravel
├── FloravelApplication.java
│
├── modules/                         # Módulos de Negócio (Bounded Contexts DDD)
│   ├── <dominio>/                   # Ex.: agendamento, auth, mae, psicologo, rh, triagem...
│   │   ├── controller/              # Fronteira HTTP / REST (@RestController)
│   │   ├── dto/                     # Contratos de entrada e saída (Request / Response DTOs)
│   │   ├── service/                 # Casos de uso e regras de negócio (@Service)
│   │   ├── model/                   # Entidades JPA e Enums (@Entity)
│   │   ├── repository/              # Persistência Spring Data JPA (@Repository)
│   │   ├── client/                  # Integrações externas (Google OAuth, SERPRO/Gov.br)
│   │   └── exception/               # Exceções específicas do domínio
│   │
│   └── ... (14 domínios isolados)
│
└── shared/                          # Infraestrutura e Utilitários Transversais
    ├── config/                      # Configurações Spring (CORS, WebMVC, Seed, SecurityBeans)
    ├── web/                         # Endpoints técnicos compartilhados (Health, OpenAPI/Swagger)
    ├── security/                    # JWT (HS256), AuthInterceptor e Criptografia LGPD (AES-GCM)
    ├── persistence/                 # Converters JPA reutilizáveis (JsonStringListConverter)
    ├── util/                        # Utilitários puros (CpfUtil, CodigoPublicoUtil)
    └── exception/                   # GlobalExceptionHandler (@RestControllerAdvice) e ErrorResponseDTO
```

### Domínios em `modules/`
* `agendamento` &bull; `auth` &bull; `denuncia` &bull; `feedback` &bull; `mae` &bull; `onboarding` &bull; `pagamento`
* `psicologo` &bull; `reuniao` &bull; `rh` &bull; `rodaconversa` &bull; `triagem` &bull; `usuario` &bull; `validacaogoverno`

---

## 🛠️ Tecnologias e Dependências

* **Java 21** (LTS) & **Spring Boot 4**
* **Spring Data JPA** / Hibernate + **MySQL 8** & **H2 Database**
* **Bean Validation** (`jakarta.validation`)
* **Segurança & LGPD:** JWT (`HS256`), Criptografia em Repouso (`AES-256-GCM`) e K-Anonimato no módulo `rh`
* **Lombok** & **JUnit 5 / Mockito**

---

## 🚀 Como Executar e Testar

### Pré-requisitos
* JDK 21 configurado (`JAVA_HOME`).
* MySQL Server ativo (ou variáveis `.env` configuradas conforme `.env.example`).

### Comandos via Maven Wrapper

```bash
# Executar a API
.\mvnw.cmd spring-boot:run

# Compilar e rodar toda a suíte de testes (48 testes)
.\mvnw.cmd clean test
```
