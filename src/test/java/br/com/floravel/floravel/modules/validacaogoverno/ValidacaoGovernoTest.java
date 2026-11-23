package br.com.floravel.floravel.modules.validacaogoverno;

import br.com.floravel.floravel.modules.validacaogoverno.client.SimuladoGovernoIdentidadeClient;
import br.com.floravel.floravel.modules.validacaogoverno.controller.ValidacaoGovernoController;
import br.com.floravel.floravel.modules.validacaogoverno.service.ValidacaoGovernoService;
import br.com.floravel.floravel.shared.util.CpfUtil;

import br.com.floravel.floravel.shared.exception.GlobalExceptionHandler;
import br.com.floravel.floravel.modules.mae.controller.MaeController;
import br.com.floravel.floravel.modules.mae.repository.MaeRepository;
import br.com.floravel.floravel.modules.mae.repository.ResponsavelLegalRepository;
import br.com.floravel.floravel.modules.mae.dto.CadastroMaeRequestDTO;
import br.com.floravel.floravel.modules.mae.dto.SinalizacaoMenorRequestDTO;
import br.com.floravel.floravel.modules.auth.repository.TokenConfirmacaoEmailRepository;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.modules.validacaogoverno.dto.GovernoValidacaoRequestDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class ValidacaoGovernoTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Autowired
    private ValidacaoGovernoController validacaoGovernoController;

    @Autowired
    private MaeController maeController;

    @Autowired
    private ValidacaoGovernoService validacaoGovernoService;

    @Autowired
    private MaeRepository maeRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private TokenConfirmacaoEmailRepository tokenRepository;

    @Autowired
    private ResponsavelLegalRepository responsavelLegalRepository;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        mockMvc = MockMvcBuilders.standaloneSetup(validacaoGovernoController, maeController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        tokenRepository.deleteAll();
        responsavelLegalRepository.deleteAll();
        maeRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve validar matematicamente o CPF pelo algoritmo Módulo 11")
    void deveValidarCpfModulo11() {
        assertTrue(CpfUtil.isValido(SimuladoGovernoIdentidadeClient.CPF_DEMO_ADULTA));
        assertTrue(CpfUtil.isValido(SimuladoGovernoIdentidadeClient.CPF_DEMO_MENOR_15));
        assertTrue(CpfUtil.isValido(SimuladoGovernoIdentidadeClient.CPF_DEMO_MASCULINO));
        assertFalse(CpfUtil.isValido("11111111111"));
        assertFalse(CpfUtil.isValido("12345678900"));
        assertEquals("***.***.***-05", CpfUtil.mascararLgpd("390.533.447-05"));
        String hash1 = CpfUtil.gerarHashUnico("390.533.447-05", "chave-teste");
        String hash2 = CpfUtil.gerarHashUnico("39053344705", "chave-teste");
        assertNotNull(hash1);
        assertEquals(64, hash1.length());
        assertEquals(hash1, hash2);
    }

    @Test
    @DisplayName("Deve impedir fraude de idade quando menor de 15 anos declara data de maior de idade")
    void deveDetectarDivergenciaAntiFraudeDeMenorDeIdade() throws Exception {
        GovernoValidacaoRequestDTO req = GovernoValidacaoRequestDTO.builder()
                .cpf(SimuladoGovernoIdentidadeClient.CPF_DEMO_MENOR_15)
                .dataNascimentoInformada(LocalDate.of(1998, 5, 10)) // Tentativa de passar por 28 anos
                .nomeInformado("Júlia Mendes")
                .build();

        mockMvc.perform(post("/api/governo/validar-identidade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpfValido").value(true))
                .andExpect(jsonPath("$.menorDeIdade").value(true))
                .andExpect(jsonPath("$.requerResponsavelLegal").value(true))
                .andExpect(jsonPath("$.divergenciaCadastral").value(true))
                .andExpect(jsonPath("$.codigoRegra").value("MENOR_EXIGE_RESPONSAVEL_ECA_ART_17"))
                .andExpect(jsonPath("$.dadosCidadao.idadeOficial").value(15));
    }

    @Test
    @DisplayName("Deve restringir CPF do sexo masculino nas rodas comunitárias garantindo o Espaço Seguro das mães")
    void deveBloquearSexoMasculinoParaProtegerEspacoSeguro() throws Exception {
        GovernoValidacaoRequestDTO req = GovernoValidacaoRequestDTO.builder()
                .cpf(SimuladoGovernoIdentidadeClient.CPF_DEMO_MASCULINO)
                .dataNascimentoInformada(LocalDate.of(1992, 3, 15))
                .nomeInformado("Carlos Eduardo")
                .build();

        mockMvc.perform(post("/api/governo/validar-identidade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpfValido").value(true))
                .andExpect(jsonPath("$.aprovadoParaCadastroMae").value(false))
                .andExpect(jsonPath("$.bloqueadoEspacoSeguro").value(true))
                .andExpect(jsonPath("$.codigoRegra").value("ESPACO_SEGURO_EXCLUSIVO_MAES"));
    }

    @Test
    @DisplayName("Deve bloquear auto-cadastro de menor de 13 anos retornando canais públicos de proteção (ECA)")
    void deveBloquearMenorDe13ERetornarCanaisEca() throws Exception {
        GovernoValidacaoRequestDTO req = GovernoValidacaoRequestDTO.builder()
                .cpf(SimuladoGovernoIdentidadeClient.CPF_DEMO_INFANCIA_11)
                .dataNascimentoInformada(LocalDate.now().minusYears(11))
                .nomeInformado("Sofia Costa")
                .build();

        mockMvc.perform(post("/api/governo/validar-identidade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aprovadoParaCadastroMae").value(false))
                .andExpect(jsonPath("$.abaixoIdadeMinima").value(true))
                .andExpect(jsonPath("$.codigoRegra").value("INFANCIA_MENOR_13_ECA"))
                .andExpect(jsonPath("$.canaisProtecaoEca[0]").value(containsString("Disque 100")));
    }

    @Test
    @DisplayName("Deve impedir cadastro de mãe com CPF masculino (422) e permitir sinalização clínica de menor")
    void deveImpedirCadastroComCpfMasculinoEPermitirSinalizacaoClinica() throws Exception {
        CadastroMaeRequestDTO cadHomem = CadastroMaeRequestDTO.builder()
                .nome("Carlos Teste")
                .email("carlos@teste.com")
                .senha("floravel123")
                .cpf(SimuladoGovernoIdentidadeClient.CPF_DEMO_MASCULINO)
                .dataNascimento(LocalDate.of(1992, 3, 15))
                .build();

        mockMvc.perform(post("/api/maes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cadHomem)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("exclusivo para mulheres")));

        CadastroMaeRequestDTO cadAdulta = CadastroMaeRequestDTO.builder()
                .nome("Mariana Verificada")
                .email("mariana.gov@teste.com")
                .senha("floravel123")
                .cpf(SimuladoGovernoIdentidadeClient.CPF_DEMO_ADULTA)
                .dataNascimento(LocalDate.of(1996, 5, 20))
                .build();

        MvcResult result = mockMvc.perform(post("/api/maes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cadAdulta)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.identidadeVerificadaGov").value(true))
                .andExpect(jsonPath("$.cpfMascarado").value("***.***.***-05"))
                .andReturn();

        // Garante que o mesmo CPF não pode ser cadastrado novamente com outro e-mail (409 Conflict)
        CadastroMaeRequestDTO cadDuplicado = CadastroMaeRequestDTO.builder()
                .nome("Outra Mãe")
                .email("outra.mae@teste.com")
                .senha("SenhaSegura123!")
                .cpf(SimuladoGovernoIdentidadeClient.CPF_DEMO_ADULTA)
                .dataNascimento(LocalDate.of(1996, 5, 20))
                .build();

        mockMvc.perform(post("/api/maes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cadDuplicado)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Este CPF já está cadastrado na plataforma Florável."));

        JsonNode created = objectMapper.readTree(result.getResponse().getContentAsString());
        String maeId = created.get("id").asText();

        SinalizacaoMenorRequestDTO sinalizacao = SinalizacaoMenorRequestDTO.builder()
                .responsavelNome("Ana Mendes")
                .responsavelTelefone("(11) 98888-1111")
                .responsavelParentesco("Mãe")
                .build();

        mockMvc.perform(patch("/api/maes/" + maeId + "/sinalizar-menor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sinalizacao)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.menorIdadeSinalizadaClinico").value(true))
                .andExpect(jsonPath("$.statusSalvaguarda").value("AGUARDANDO_RESPONSAVEL_ECA"));
    }

    @Test
    @DisplayName("Deve retornar status da integração governamental ativo")
    void deveRetornarStatusIntegracao() throws Exception {
        mockMvc.perform(get("/api/governo/status-integracao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provedorAtivo").value("SIMULADO_DEMO_DAY"))
                .andExpect(jsonPath("$.regrasAtivas.filtroEspacoSeguroSexoFeminino").value(true));
    }
}
