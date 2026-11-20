package br.com.floravel.floravel.modules.psicologo;

import br.com.floravel.floravel.modules.psicologo.controller.PsicologoController;
import br.com.floravel.floravel.modules.psicologo.repository.PsicologoRepository;

import br.com.floravel.floravel.shared.exception.GlobalExceptionHandler;
import br.com.floravel.floravel.shared.security.AesGcmAttributeConverter;
import br.com.floravel.floravel.shared.util.CodigoPublicoUtil;
import br.com.floravel.floravel.shared.security.JwtService;
import br.com.floravel.floravel.modules.auth.service.AuthService;
import br.com.floravel.floravel.modules.auth.client.GoogleOAuthClient;
import br.com.floravel.floravel.modules.auth.repository.TokenConfirmacaoEmailRepository;
import br.com.floravel.floravel.modules.auth.dto.LoginResponseDTO;
import br.com.floravel.floravel.modules.auth.dto.OAuthGoogleRequestDTO;
import br.com.floravel.floravel.modules.mae.repository.MaeRepository;
import br.com.floravel.floravel.modules.psicologo.dto.AgendaPsicologoDTO;
import br.com.floravel.floravel.modules.psicologo.dto.AtualizarPsicologoRequestDTO;
import br.com.floravel.floravel.modules.psicologo.dto.CadastroPsicologoRequestDTO;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class PsicologoPersistenciaAndSecurityTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private PsicologoController psicologoController;

    @Autowired
    private PsicologoRepository psicologoRepository;

    @Autowired
    private MaeRepository maeRepository;

    @Autowired
    private TokenConfirmacaoEmailRepository tokenRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private WebApplicationContext wac;

    @MockitoBean
    private GoogleOAuthClient googleOAuthClient;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(psicologoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        tokenRepository.deleteAll();
        psicologoRepository.deleteAll();
        maeRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve criptografar e descriptografar dados sensíveis com AES-256-GCM e suportar legado")
    void deveCriptografarEDescriptografarAesGcm() {
        AesGcmAttributeConverter converter = new AesGcmAttributeConverter();
        String original = "(11) 99887-6655";

        String cifrado1 = converter.convertToDatabaseColumn(original);
        String cifrado2 = converter.convertToDatabaseColumn(original);

        assertNotNull(cifrado1);
        assertTrue(cifrado1.startsWith("enc:v1:"));
        assertNotEquals(cifrado1, cifrado2, "IV aleatório deve gerar ciphertexts distintos");
        assertEquals(original, converter.convertToEntityAttribute(cifrado1));
        assertEquals(original, converter.convertToEntityAttribute(cifrado2));
        assertEquals("texto-legado", converter.convertToEntityAttribute("texto-legado"));
    }

    @Test
    @DisplayName("Deve gerar e normalizar código público opaco #FLR-XXXXXX sem expor ID interno")
    void deveGerarENormalizarCodigoPublicoOpaco() {
        String codigo = CodigoPublicoUtil.gerarCodigoPublico();
        assertTrue(codigo.startsWith("FLR-"));
        assertEquals(10, codigo.length());
        assertEquals(codigo, CodigoPublicoUtil.normalizar(" #" + codigo.toLowerCase() + " "));
    }

    @Test
    @DisplayName("Deve persistir perfil completo, graduações, medalhas e agenda da psicóloga no banco via API")
    void devePersistirPerfilEAgendaDaPsicologa() throws Exception {
        CadastroPsicologoRequestDTO cadastro = CadastroPsicologoRequestDTO.builder()
                .nome("Dra. Helena Souza")
                .email("helena.persistencia@floravel.com.br")
                .senha("floravel123")
                .crp("06/998877")
                .especialidade("Psicologia Perinatal")
                .abordagem("Psicanálise")
                .valorConsulta(new BigDecimal("90.00"))
                .build();

        MvcResult created = mockMvc.perform(post("/api/psicologos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cadastro)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoPublico").isNotEmpty())
                .andReturn();

        String psiId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        AtualizarPsicologoRequestDTO updatePerfil = AtualizarPsicologoRequestDTO.builder()
                .nome("Dra. Helena Souza")
                .especialidade("Psicologia Perinatal & Parentalidade")
                .abordagem("Escuta Perinatal Humanizada")
                .graduacoes(List.of("USP Psicologia", "Instituto Gerar Perinatal"))
                .medalhasConquistadas(List.of("guardia-puerperio", "escuta-5-estrelas"))
                .patenteDestaque("guardia-puerperio")
                .build();

        mockMvc.perform(put("/api/psicologos/" + psiId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePerfil)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.especialidade").value("Psicologia Perinatal & Parentalidade"))
                .andExpect(jsonPath("$.graduacoes[0]").value("USP Psicologia"))
                .andExpect(jsonPath("$.medalhasConquistadas[1]").value("escuta-5-estrelas"));

        AgendaPsicologoDTO agendaUpdate = AgendaPsicologoDTO.builder()
                .diasDisponiveis(List.of("Segunda", "Quinta"))
                .horariosDisponiveis(List.of("18:30", "08:30", "14:00"))
                .duracaoSessaoMinutos(50)
                .recorrenciaSemanal(true)
                .modalidadeVaga("Fundo Solidário Florável")
                .build();

        mockMvc.perform(put("/api/psicologos/" + psiId + "/agenda")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(agendaUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horariosDisponiveis[0]").value("08:30"))
                .andExpect(jsonPath("$.diasDisponiveis[1]").value("Quinta"));

        mockMvc.perform(get("/api/psicologos/" + psiId + "/agenda"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duracaoSessaoMinutos").value(50));
    }

    @Test
    @DisplayName("Deve autenticar e provisionar usuária via Google OAuth2 gerando código público opaco")
    void deveAutenticarComGoogleOAuth2() {
        when(googleOAuthClient.verificarIdToken("google-id-token-valido"))
                .thenReturn(new GoogleOAuthClient.GoogleUserInfo(
                        "mae.google@gmail.com",
                        "Clara Oliveira",
                        "https://lh3.googleusercontent.com/avatar.jpg"
                ));

        LoginResponseDTO resposta = authService.autenticarComGoogle(
                OAuthGoogleRequestDTO.builder()
                        .idToken("google-id-token-valido")
                        .tipoPerfil("MAE")
                        .build()
        );

        assertEquals("mae.google@gmail.com", resposta.getEmail());
        assertEquals("MAE", resposta.getTipoPerfil());
        assertTrue(resposta.getEmailVerificado());
        assertNotNull(resposta.getCodigoPublico());
        assertTrue(resposta.getCodigoPublico().startsWith("FLR-"));
        assertNotNull(resposta.getTokenSessao());
        assertEquals(3, resposta.getTokenSessao().split("\\.").length, "Deve emitir JWT HS256 válido com 3 segmentos");
        JwtService.JwtClaims claims = jwtService.validarToken(resposta.getTokenSessao());
        assertNotNull(claims);
        assertEquals("MAE", claims.getRole());
    }

    @Test
    @DisplayName("Deve bloquear rotas privadas sem JWT (401), impedir IDOR/papel indevido (403) e liberar dono autenticado (200)")
    void deveEnforcarJwtEAutorizacaoNasRotasWeb() throws Exception {
        MockMvc webMvc = MockMvcBuilders.webAppContextSetup(wac).build();

        // Rota pública de catálogo funciona sem token
        webMvc.perform(get("/api/psicologos"))
                .andExpect(status().isOk());

        // Listagem privada de mães exige token (401)
        webMvc.perform(get("/api/maes"))
                .andExpect(status().isUnauthorized());

        // Token de Mãe não pode acessar relatório corporativo RH B2B (403)
        String jwtMae = jwtService.gerarToken("user-mae-1", "mae-1", "FLR-MAE111", "MAE");
        webMvc.perform(get("/api/rh/empresas/emp-1/relatorio-k-anonimato")
                        .header("Authorization", "Bearer " + jwtMae))
                .andExpect(status().isForbidden());

        // Cadastra psicóloga para testar anti-IDOR no PUT
        CadastroPsicologoRequestDTO cadastro = CadastroPsicologoRequestDTO.builder()
                .nome("Dra. Segurança")
                .email("seguranca@floravel.com.br")
                .senha("floravel123")
                .crp("06/771122")
                .build();
        MvcResult created = webMvc.perform(post("/api/psicologos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cadastro)))
                .andExpect(status().isCreated())
                .andReturn();
        String psiId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        AtualizarPsicologoRequestDTO update = AtualizarPsicologoRequestDTO.builder()
                .especialidade("Psicologia Perinatal")
                .build();

        // Outra psicóloga tentando editar perfil alheio -> 403 IDOR bloqueado
        String jwtOutraPsi = jwtService.gerarToken("user-psi-2", "outro-id", "FLR-PSI999", "PSICOLOGO");
        webMvc.perform(put("/api/psicologos/" + psiId)
                        .header("Authorization", "Bearer " + jwtOutraPsi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isForbidden());

        // Própria psicóloga dona do ID -> 200 OK
        String jwtDonaPsi = jwtService.gerarToken("user-psi-1", psiId, "FLR-PSI111", "PSICOLOGO");
        webMvc.perform(put("/api/psicologos/" + psiId)
                        .header("Authorization", "Bearer " + jwtDonaPsi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.especialidade").value("Psicologia Perinatal"));
    }
}
