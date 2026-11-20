package br.com.floravel.floravel.modules.auth.controller;

import br.com.floravel.floravel.modules.auth.dto.ConfirmarEmailRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.EsqueciSenhaRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.LoginRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.RedefinirSenhaRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.ReenviarCodigoRequestDTO;
import br.com.floravel.floravel.modules.auth.model.TokenConfirmacaoEmail;
import br.com.floravel.floravel.modules.auth.model.TokenRecuperacaoSenha;
import br.com.floravel.floravel.modules.auth.repository.TokenConfirmacaoEmailRepository;
import br.com.floravel.floravel.modules.auth.repository.TokenRecuperacaoSenhaRepository;
import br.com.floravel.floravel.modules.auth.service.AuthService;
import br.com.floravel.floravel.modules.auth.service.EmailService;
import br.com.floravel.floravel.modules.mae.model.Mae;
import br.com.floravel.floravel.modules.mae.repository.MaeRepository;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.exception.GlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AuthControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private AuthController authController;

    @Autowired
    private AuthService authService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MaeRepository maeRepository;

    @Autowired
    private TokenConfirmacaoEmailRepository tokenRepository;

    @Autowired
    private TokenRecuperacaoSenhaRepository tokenRecuperacaoSenhaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoSpyBean
    private EmailService emailService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        limparBanco();
    }

    @AfterEach
    void tearDown() {
        limparBanco();
    }

    private void limparBanco() {
        tokenRecuperacaoSenhaRepository.deleteAll();
        tokenRepository.deleteAll();
        maeRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve confirmar e-mail com código de 6 dígitos válido e enviar e-mail de boas-vindas apenas uma vez")
    void deveConfirmarEmailComCodigoValido() throws Exception {
        Usuario usuario = Usuario.builder()
                .nome("Mariana Teste")
                .email("mariana.confirmacao@email.com")
                .senha("senha123")
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(false)
                .build();

        Mae mae = Mae.builder()
                .usuario(usuario)
                .dataNascimento(LocalDate.of(1995, 3, 10))
                .build();
        mae = maeRepository.save(mae);
        usuario = mae.getUsuario();

        authService.gerarEEnviarCodigoConfirmacao(usuario);

        TokenConfirmacaoEmail token = tokenRepository
                .findFirstByUsuarioAndUsadoFalseOrderByDataCriacaoDesc(usuario)
                .orElseThrow();

        ConfirmarEmailRequestDTO request = ConfirmarEmailRequestDTO.builder()
                .email("mariana.confirmacao@email.com")
                .codigo(token.getCodigo())
                .build();

        mockMvc.perform(post("/api/auth/confirmar-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificado").value(true))
                .andExpect(jsonPath("$.email").value("mariana.confirmacao@email.com"))
                .andExpect(jsonPath("$.mensagem").exists());

        verify(emailService, timeout(3000).times(1))
                .enviarEmailBoasVindas("mariana.confirmacao@email.com", "Mariana Teste");

        // Reenvio de confirmação quando já verificado deve ser idempotente e não disparar segundo boas-vindas
        mockMvc.perform(post("/api/auth/confirmar-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificado").value(true));

        verify(emailService, after(300).times(1))
                .enviarEmailBoasVindas("mariana.confirmacao@email.com", "Mariana Teste");

        Usuario usuarioAtualizado = usuarioRepository.findById(usuario.getId()).orElseThrow();
        assertTrue(usuarioAtualizado.getEmailVerificado());

        TokenConfirmacaoEmail tokenAtualizado = tokenRepository.findById(token.getId()).orElseThrow();
        assertTrue(tokenAtualizado.getUsado());
    }

    @Test
    @DisplayName("Deve retornar 400 Bad Request ao informar código incorreto")
    void deveRetornar400ParaCodigoIncorreto() throws Exception {
        Usuario usuario = Usuario.builder()
                .nome("Clara Teste")
                .email("clara@email.com")
                .senha("senha123")
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(false)
                .build();
        usuario = usuarioRepository.save(usuario);

        authService.gerarEEnviarCodigoConfirmacao(usuario);

        ConfirmarEmailRequestDTO requestIncorreto = ConfirmarEmailRequestDTO.builder()
                .email("clara@email.com")
                .codigo("000000")
                .build();

        mockMvc.perform(post("/api/auth/confirmar-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestIncorreto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Código Inválido"));

        Usuario usuarioAindaNaoVerificado = usuarioRepository.findById(usuario.getId()).orElseThrow();
        assertFalse(usuarioAindaNaoVerificado.getEmailVerificado());
    }

    @Test
    @DisplayName("Deve reenviar código de 6 dígitos com sucesso")
    void deveReenviarCodigoComSucesso() throws Exception {
        Usuario usuario = Usuario.builder()
                .nome("Ana Reenvio")
                .email("ana.reenvio@email.com")
                .senha("senha123")
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(false)
                .build();
        usuario = usuarioRepository.save(usuario);

        authService.gerarEEnviarCodigoConfirmacao(usuario);

        ReenviarCodigoRequestDTO requestReenvio = ReenviarCodigoRequestDTO.builder()
                .email("ana.reenvio@email.com")
                .build();

        mockMvc.perform(post("/api/auth/reenviar-codigo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestReenvio)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana.reenvio@email.com"))
                .andExpect(jsonPath("$.mensagem").exists());
    }

    @Test
    @DisplayName("Deve realizar login com sucesso e retornar tokenSessao JWT e perfilId")
    void deveRealizarLoginComSucesso() throws Exception {
        Usuario usuario = Usuario.builder()
                .nome("Mariana Login")
                .email("mariana.login@email.com")
                .senha(passwordEncoder.encode("senhaSegura123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build();
        usuarioRepository.save(usuario);

        LoginRequestDTO loginDto = LoginRequestDTO.builder()
                .email("mariana.login@email.com")
                .senha("senhaSegura123")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("mariana.login@email.com"))
                .andExpect(jsonPath("$.tipoPerfil").value("MAE"))
                .andExpect(jsonPath("$.tokenSessao").isNotEmpty());
    }

    @Test
    @DisplayName("Deve solicitar recuperação de senha para e-mail conhecido, salvar hash BCrypt e disparar e-mail assíncrono")
    void deveSolicitarRecuperacaoSenhaParaEmailConhecido() throws Exception {
        Usuario usuario = usuarioRepository.save(Usuario.builder()
                .nome("Helena Recuperacao")
                .email("helena.reset@email.com")
                .senha(passwordEncoder.encode("senhaAntiga123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        EsqueciSenhaRequestDTO request = EsqueciSenhaRequestDTO.builder()
                .email("helena.reset@email.com")
                .build();

        mockMvc.perform(post("/api/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("helena.reset@email.com"))
                .andExpect(jsonPath("$.expiracaoMinutos").value(15))
                .andExpect(jsonPath("$.mensagem").isNotEmpty());

        ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, timeout(3000).times(1))
                .enviarCodigoRecuperacaoSenha(eq("helena.reset@email.com"), eq("Helena Recuperacao"), codigoCaptor.capture());

        String codigoGerado = codigoCaptor.getValue();
        assertTrue(codigoGerado.matches("^\\d{6}$"));

        TokenRecuperacaoSenha tokenSalvo = tokenRecuperacaoSenhaRepository
                .findFirstByUsuarioAndUsadoFalseOrderByDataCriacaoDescIdDesc(usuario)
                .orElseThrow();
        assertFalse(tokenSalvo.getUsado());
        assertNotEquals(codigoGerado, tokenSalvo.getCodigoHash());
        assertTrue(passwordEncoder.matches(codigoGerado, tokenSalvo.getCodigoHash()));
    }

    @Test
    @DisplayName("Deve retornar 200 sem vazar existência de conta para e-mail desconhecido")
    void deveRetornar200SemVazarExistenciaParaEmailDesconhecido() throws Exception {
        EsqueciSenhaRequestDTO request = EsqueciSenhaRequestDTO.builder()
                .email("naoexiste@email.com")
                .build();

        mockMvc.perform(post("/api/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("naoexiste@email.com"))
                .andExpect(jsonPath("$.expiracaoMinutos").value(15))
                .andExpect(jsonPath("$.mensagem").isNotEmpty());

        assertEquals(0, tokenRecuperacaoSenhaRepository.count());
        verify(emailService, after(300).never())
                .enviarCodigoRecuperacaoSenha(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Deve aceitar e-mail com espaços e maiúsculas em esqueci-senha e redefinir-senha")
    void deveAceitarEmailComEspacosEMaiusculasNoEsqueciERedefinirSenha() throws Exception {
        usuarioRepository.save(Usuario.builder()
                .nome("Camila Espaco")
                .email("camila.espaco@email.com")
                .senha(passwordEncoder.encode("senhaInicial123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        mockMvc.perform(post("/api/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"  CAMILA.Espaco@Email.COM  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("camila.espaco@email.com"))
                .andExpect(jsonPath("$.expiracaoMinutos").value(15));

        ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, timeout(3000).times(1))
                .enviarCodigoRecuperacaoSenha(eq("camila.espaco@email.com"), eq("Camila Espaco"), codigoCaptor.capture());

        String payloadReset = """
                {
                  "email": "  CAMILA.Espaco@Email.COM ",
                  "codigo": " %s ",
                  "novaSenha": "novaSenhaSegura456"
                }
                """.formatted(codigoCaptor.getValue());

        mockMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadReset))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redefinida").value(true))
                .andExpect(jsonPath("$.email").value("camila.espaco@email.com"));
    }

    @Test
    @DisplayName("Deve invalidar tokens anteriores ao solicitar novo código de recuperação")
    void deveInvalidarTokensAnterioresAoSolicitarNovoCodigoRecuperacao() throws Exception {
        usuarioRepository.save(Usuario.builder()
                .nome("Lia Tokens")
                .email("lia.tokens@email.com")
                .senha(passwordEncoder.encode("senha12345"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        EsqueciSenhaRequestDTO request = EsqueciSenhaRequestDTO.builder()
                .email("lia.tokens@email.com")
                .build();

        mockMvc.perform(post("/api/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, timeout(3000).times(2))
                .enviarCodigoRecuperacaoSenha(eq("lia.tokens@email.com"), eq("Lia Tokens"), codigoCaptor.capture());

        List<String> codigos = codigoCaptor.getAllValues();
        String primeiroCodigo = codigos.get(0);
        String segundoCodigo = codigos.get(1);

        List<TokenRecuperacaoSenha> todosTokens = tokenRecuperacaoSenhaRepository.findAll();
        assertEquals(2, todosTokens.size());
        long ativos = todosTokens.stream().filter(t -> !Boolean.TRUE.equals(t.getUsado())).count();
        assertEquals(1, ativos);

        // Primeiro código invalidado não deve funcionar (exceto colisão raríssima 1 em 1.000.000)
        if (!primeiroCodigo.equals(segundoCodigo)) {
            mockMvc.perform(post("/api/auth/redefinir-senha")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(RedefinirSenhaRequestDTO.builder()
                                    .email("lia.tokens@email.com")
                                    .codigo(primeiroCodigo)
                                    .novaSenha("novaSenha999")
                                    .build())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("Código Inválido"));
        }

        // Segundo código deve funcionar
        mockMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RedefinirSenhaRequestDTO.builder()
                                .email("lia.tokens@email.com")
                                .codigo(segundoCodigo)
                                .novaSenha("novaSenha999")
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redefinida").value(true));
    }

    @Test
    @DisplayName("Deve redefinir senha com código válido, marcar token como usado e autenticar com nova senha")
    void deveRedefinirSenhaComCodigoValidoEMarcarTokenComoUsado() throws Exception {
        Usuario usuario = usuarioRepository.save(Usuario.builder()
                .nome("Beatriz Redefinir")
                .email("beatriz.reset@email.com")
                .senha(passwordEncoder.encode("senhaAntiga123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        mockMvc.perform(post("/api/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(EsqueciSenhaRequestDTO.builder()
                                .email("beatriz.reset@email.com")
                                .build())))
                .andExpect(status().isOk());

        ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, timeout(3000).times(1))
                .enviarCodigoRecuperacaoSenha(eq("beatriz.reset@email.com"), eq("Beatriz Redefinir"), codigoCaptor.capture());

        String codigo = codigoCaptor.getValue();

        mockMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RedefinirSenhaRequestDTO.builder()
                                .email("beatriz.reset@email.com")
                                .codigo(codigo)
                                .novaSenha("novaSenhaForte123")
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redefinida").value(true))
                .andExpect(jsonPath("$.email").value("beatriz.reset@email.com"))
                .andExpect(jsonPath("$.mensagem").isNotEmpty());

        assertTrue(tokenRecuperacaoSenhaRepository
                .findFirstByUsuarioAndUsadoFalseOrderByDataCriacaoDescIdDesc(usuario)
                .isEmpty());

        // Senha antiga deve falhar (422)
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(LoginRequestDTO.builder()
                                .email("beatriz.reset@email.com")
                                .senha("senhaAntiga123")
                                .build())))
                .andExpect(status().isUnprocessableEntity());

        // Nova senha deve autenticar com JWT (200)
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(LoginRequestDTO.builder()
                                .email("beatriz.reset@email.com")
                                .senha("novaSenhaForte123")
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenSessao").isNotEmpty());
    }

    @Test
    @DisplayName("Deve retornar 400 Código Inválido quando código de recuperação for incorreto")
    void deveRetornar400QuandoCodigoRecuperacaoForIncorreto() throws Exception {
        Usuario usuario = usuarioRepository.save(Usuario.builder()
                .nome("Sofia Erro")
                .email("sofia.erro@email.com")
                .senha(passwordEncoder.encode("senhaOriginal123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        tokenRecuperacaoSenhaRepository.save(TokenRecuperacaoSenha.builder()
                .usuario(usuario)
                .codigoHash(passwordEncoder.encode("654321"))
                .dataExpiracao(LocalDateTime.now().plusMinutes(15))
                .usado(false)
                .build());

        mockMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RedefinirSenhaRequestDTO.builder()
                                .email("sofia.erro@email.com")
                                .codigo("000000")
                                .novaSenha("novaSenha123")
                                .build())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Código Inválido"));

        TokenRecuperacaoSenha tokenAindaAtivo = tokenRecuperacaoSenhaRepository
                .findFirstByUsuarioAndUsadoFalseOrderByDataCriacaoDescIdDesc(usuario)
                .orElseThrow();
        assertFalse(tokenAindaAtivo.getUsado());
    }

    @Test
    @DisplayName("Deve retornar 400 Código Expirado quando código de recuperação válido estiver expirado")
    void deveRetornar400QuandoCodigoRecuperacaoEstiverExpirado() throws Exception {
        Usuario usuario = usuarioRepository.save(Usuario.builder()
                .nome("Juliana Expirada")
                .email("juliana.expirada@email.com")
                .senha(passwordEncoder.encode("senhaOriginal123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        tokenRecuperacaoSenhaRepository.save(TokenRecuperacaoSenha.builder()
                .usuario(usuario)
                .codigoHash(passwordEncoder.encode("123456"))
                .dataExpiracao(LocalDateTime.now().minusMinutes(1))
                .usado(false)
                .build());

        // Código errado em token expirado não deve vazar expiração -> Código Inválido
        mockMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RedefinirSenhaRequestDTO.builder()
                                .email("juliana.expirada@email.com")
                                .codigo("999999")
                                .novaSenha("novaSenha123")
                                .build())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Código Inválido"));

        // Código correspondente em token expirado -> Código Expirado
        mockMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RedefinirSenhaRequestDTO.builder()
                                .email("juliana.expirada@email.com")
                                .codigo("123456")
                                .novaSenha("novaSenha123")
                                .build())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Código Expirado"));
    }

    @Test
    @DisplayName("Deve retornar 400 Código Inválido ao tentar reutilizar código de recuperação já consumido")
    void deveRetornar400QuandoCodigoRecuperacaoForReutilizado() throws Exception {
        Usuario usuario = usuarioRepository.save(Usuario.builder()
                .nome("Marina Reuso")
                .email("marina.reuso@email.com")
                .senha(passwordEncoder.encode("senhaOriginal123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        tokenRecuperacaoSenhaRepository.save(TokenRecuperacaoSenha.builder()
                .usuario(usuario)
                .codigoHash(passwordEncoder.encode("246810"))
                .dataExpiracao(LocalDateTime.now().plusMinutes(15))
                .usado(false)
                .build());

        RedefinirSenhaRequestDTO dto = RedefinirSenhaRequestDTO.builder()
                .email("marina.reuso@email.com")
                .codigo("246810")
                .novaSenha("novaSenhaValida1")
                .build();

        mockMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redefinida").value(true));

        mockMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Código Inválido"));
    }

    @Test
    @DisplayName("Deve retornar 400 Dados Inválidos para falhas de validação em esqueci-senha e redefinir-senha")
    void deveRetornar400ParaErrosDeValidacaoEmEsqueciERedefinirSenha() throws Exception {
        mockMvc.perform(post("/api/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"email-invalido\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Dados Inválidos"))
                .andExpect(jsonPath("$.validationErrors.email").exists());

        mockMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"invalido\", \"codigo\": \"12ab\", \"novaSenha\": \"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Dados Inválidos"))
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.codigo").exists())
                .andExpect(jsonPath("$.validationErrors.novaSenha").exists());
    }

    @Test
    @DisplayName("Deve permitir acesso público via JwtAuthInterceptor para /api/auth/esqueci-senha e /api/auth/redefinir-senha")
    void devePermitirAcessoPublicoParaEsqueciERedefinirSenhaViaJwtAuthInterceptor() throws Exception {
        MockMvc fullMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();

        Usuario usuario = usuarioRepository.save(Usuario.builder()
                .nome("Paula Publica")
                .email("paula.publica@email.com")
                .senha(passwordEncoder.encode("senhaPublica123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        fullMvc.perform(post("/api/auth/esqueci-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"paula.publica@email.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiracaoMinutos").value(15));

        ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, timeout(3000).times(1))
                .enviarCodigoRecuperacaoSenha(eq("paula.publica@email.com"), eq("Paula Publica"), codigoCaptor.capture());

        // Mesmo com header Bearer expirado/inválido, rotas /api/auth/** devem permanecer acessíveis
        fullMvc.perform(post("/api/auth/redefinir-senha")
                        .header("Authorization", "Bearer token-invalido-expirado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RedefinirSenhaRequestDTO.builder()
                                .email(usuario.getEmail())
                                .codigo(codigoCaptor.getValue())
                                .novaSenha("novaSenhaPublica456")
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redefinida").value(true));
    }

    @Test
    @DisplayName("Deve redefinir senha com sucesso no limite exato de 72 bytes e autenticar em seguida")
    void deveRedefinirSenhaComSucessoNoLimiteExatoDe72Bytes() throws Exception {
        MockMvc fullMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        String senha72Bytes = "P".repeat(72);

        Usuario usuario = usuarioRepository.save(Usuario.builder()
                .nome("Camila Limite72")
                .email("camila.limite72@email.com")
                .senha(passwordEncoder.encode("senhaAnterior123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        tokenRecuperacaoSenhaRepository.save(TokenRecuperacaoSenha.builder()
                .usuario(usuario)
                .codigoHash(passwordEncoder.encode("112233"))
                .dataExpiracao(LocalDateTime.now().plusMinutes(15))
                .usado(false)
                .build());

        fullMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RedefinirSenhaRequestDTO.builder()
                                .email("camila.limite72@email.com")
                                .codigo("112233")
                                .novaSenha(senha72Bytes)
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redefinida").value(true));

        fullMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(LoginRequestDTO.builder()
                                .email("camila.limite72@email.com")
                                .senha(senha72Bytes)
                                .build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenSessao").isNotEmpty());
    }

    @Test
    @DisplayName("Deve retornar 400 Dados Inválidos quando novaSenha exceder 72 caracteres ASCII")
    void deveRetornar400QuandoNovaSenhaExceder72CaracteresAscii() throws Exception {
        MockMvc fullMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();

        Usuario usuario = usuarioRepository.save(Usuario.builder()
                .nome("Larissa Ascii")
                .email("larissa.ascii@email.com")
                .senha(passwordEncoder.encode("senhaAnterior123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        TokenRecuperacaoSenha token = tokenRecuperacaoSenhaRepository.save(TokenRecuperacaoSenha.builder()
                .usuario(usuario)
                .codigoHash(passwordEncoder.encode("445566"))
                .dataExpiracao(LocalDateTime.now().plusMinutes(15))
                .usado(false)
                .build());

        for (String senhaLonga : List.of("P".repeat(73), "P".repeat(80))) {
            fullMvc.perform(post("/api/auth/redefinir-senha")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(RedefinirSenhaRequestDTO.builder()
                                    .email("larissa.ascii@email.com")
                                    .codigo("445566")
                                    .novaSenha(senhaLonga)
                                    .build())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.error").value("Dados Inválidos"))
                    .andExpect(jsonPath("$.validationErrors.novaSenha").exists());
        }

        TokenRecuperacaoSenha tokenAindaAtivo = tokenRecuperacaoSenhaRepository.findById(token.getId()).orElseThrow();
        assertFalse(tokenAindaAtivo.getUsado());
    }

    @Test
    @DisplayName("Deve retornar 400 Dados Inválidos quando novaSenha exceder 72 bytes em UTF-8 multibyte")
    void deveRetornar400QuandoNovaSenhaExceder72BytesEmUtf8Multibyte() throws Exception {
        MockMvc fullMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();

        Usuario usuario = usuarioRepository.save(Usuario.builder()
                .nome("Bianca Multibyte")
                .email("bianca.utf8@email.com")
                .senha(passwordEncoder.encode("senhaAnterior123"))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        TokenRecuperacaoSenha token = tokenRecuperacaoSenhaRepository.save(TokenRecuperacaoSenha.builder()
                .usuario(usuario)
                .codigoHash(passwordEncoder.encode("778899"))
                .dataExpiracao(LocalDateTime.now().plusMinutes(15))
                .usado(false)
                .build());

        // 40 caracteres * 2 bytes UTF-8 = 80 bytes (> 72 bytes, porém <= 72 chars)
        fullMvc.perform(post("/api/auth/redefinir-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RedefinirSenhaRequestDTO.builder()
                                .email("bianca.utf8@email.com")
                                .codigo("778899")
                                .novaSenha("é".repeat(40))
                                .build())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Dados Inválidos"))
                .andExpect(jsonPath("$.validationErrors.novaSenhaDentroDoLimiteBytes").exists());

        TokenRecuperacaoSenha tokenAindaAtivo = tokenRecuperacaoSenhaRepository.findById(token.getId()).orElseThrow();
        assertFalse(tokenAindaAtivo.getUsado());
    }

    @Test
    @DisplayName("Deve rejeitar login com 422 quando senha exceder 72 bytes mesmo compartilhando prefixo válido")
    void deveRejeitarLoginCom422QuandoSenhaExceder72BytesMesmoComPrefixoValido() throws Exception {
        MockMvc fullMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        String senha72 = "P".repeat(72);

        usuarioRepository.save(Usuario.builder()
                .nome("Daniela Truncamento")
                .email("daniela.truncamento@email.com")
                .senha(passwordEncoder.encode(senha72))
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        for (String senhaMaiorQue72 : List.of(senha72 + "extra", "P".repeat(80))) {
            fullMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(LoginRequestDTO.builder()
                                    .email("daniela.truncamento@email.com")
                                    .senha(senhaMaiorQue72)
                                    .build())))
                    .andExpect(status().isUnprocessableEntity());
        }
    }
}
