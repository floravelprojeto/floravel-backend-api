package br.com.floravel.floravel.modules.rh.controller;

import br.com.floravel.floravel.modules.mae.model.Mae;
import br.com.floravel.floravel.modules.mae.repository.MaeRepository;
import br.com.floravel.floravel.modules.rh.dto.AtivacaoLicencaRequestDTO;
import br.com.floravel.floravel.modules.rh.dto.AtualizarEmpresaRequestDTO;
import br.com.floravel.floravel.modules.rh.dto.ConviteLicencaRequestDTO;
import br.com.floravel.floravel.modules.rh.model.Empresa;
import br.com.floravel.floravel.modules.rh.model.LicencaColaboradora;
import br.com.floravel.floravel.modules.rh.repository.EmpresaRepository;
import br.com.floravel.floravel.modules.rh.repository.LicencaColaboradoraRepository;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class RhCorporativoControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private LicencaColaboradoraRepository licencaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MaeRepository maeRepository;

    @Autowired
    private JwtService jwtService;

    private Empresa empresaA;
    private Empresa empresaB;
    private Mae maeReal;
    private String jwtRhA;
    private String jwtRhSemEmpresa;
    private String jwtMae;
    private String jwtPsi;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String cnpjA = "11.222.333/0001-" + String.format("%02d", Math.abs(suffix.hashCode()) % 90 + 10);
        String cnpjB = "22.333.444/0001-" + String.format("%02d", Math.abs((suffix + "b").hashCode()) % 90 + 10);

        empresaA = empresaRepository.save(Empresa.builder()
                .nome("Empresa Alfa S.A.")
                .cnpj(cnpjA)
                .status("ATIVA")
                .build());

        empresaB = empresaRepository.save(Empresa.builder()
                .nome("Empresa Beta Ltda")
                .cnpj(cnpjB)
                .status("ATIVA")
                .build());

        Usuario gestorRhA = usuarioRepository.save(Usuario.builder()
                .nome("Gestora Alfa")
                .email("rh.alfa." + suffix + "@alfa.com.br")
                .senha("$2a$10$hashFakeParaTesteIntegracao0000000000000000000000000")
                .tipoPerfil(TipoPerfil.RH)
                .emailVerificado(true)
                .empresaId(empresaA.getId())
                .build());

        Usuario gestorRhSemEmpresa = usuarioRepository.save(Usuario.builder()
                .nome("Gestora Sem Empresa")
                .email("rh.sem." + suffix + "@alfa.com.br")
                .senha("$2a$10$hashFakeParaTesteIntegracao0000000000000000000000000")
                .tipoPerfil(TipoPerfil.RH)
                .emailVerificado(true)
                .empresaId(null)
                .build());

        Usuario userMae = Usuario.builder()
                .nome("Mãe Teste RH")
                .email("mae.rh." + suffix + "@teste.com.br")
                .senha("$2a$10$hashFakeParaTesteIntegracao0000000000000000000000000")
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build();
        maeReal = maeRepository.save(Mae.builder().usuario(userMae).build());

        jwtRhA = jwtService.gerarToken(gestorRhA.getId(), gestorRhA.getId(), gestorRhA.getCodigoPublico(), "RH");
        jwtRhSemEmpresa = jwtService.gerarToken(gestorRhSemEmpresa.getId(), gestorRhSemEmpresa.getId(), gestorRhSemEmpresa.getCodigoPublico(), "RH");
        jwtMae = jwtService.gerarToken(maeReal.getUsuario().getId(), maeReal.getId(), maeReal.getUsuario().getCodigoPublico(), "MAE");
        jwtPsi = jwtService.gerarToken("usr-psi-1", "psi-1", "FLR-PSI001", "PSICOLOGO");
    }

    @Test
    @DisplayName("Deve exigir autenticação JWT (401) em todas as rotas RH sem token")
    void deveRetornar401SemToken() throws Exception {
        mockMvc.perform(get("/api/rh/empresas/atual")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/rh/empresas/" + empresaA.getId() + "/licencas")).andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/rh/licencas/qualquer/revogar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/rh/licencas/ativar")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tokenConvite\":\"x\",\"maeId\":\"y\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Deve bloquear MAE e PSICOLOGO com 403 em todas as rotas RH exceto ativação pela MAE")
    void deveBloquearPerfisNaoRhCom403() throws Exception {
        mockMvc.perform(get("/api/rh/empresas/atual").header("Authorization", "Bearer " + jwtMae))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/rh/empresas/atual").header("Authorization", "Bearer " + jwtPsi))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/rh/licencas/fake-id/revogar").header("Authorization", "Bearer " + jwtMae))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/rh/licencas/fake-id/reativar").header("Authorization", "Bearer " + jwtPsi))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/rh/licencas/fake-id/reenviar").header("Authorization", "Bearer " + jwtMae))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/rh/empresas/" + empresaA.getId() + "/licencas").header("Authorization", "Bearer " + jwtPsi))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Deve bloquear acesso cross-tenant anti-IDOR (403) e RH sem empresa vinculada (403)")
    void deveBloquearCrossTenantAntiIdor() throws Exception {
        LicencaColaboradora licencaB = licencaRepository.save(LicencaColaboradora.builder()
                .empresaId(empresaB.getId())
                .nomeColaboradora("Colaboradora Beta")
                .emailCorporativo("beta@beta.com.br")
                .departamento("Design")
                .status("PENDENTE")
                .tokenConvite("FLR-B2B-" + UUID.randomUUID())
                .build());

        mockMvc.perform(get("/api/rh/empresas/atual").header("Authorization", "Bearer " + jwtRhSemEmpresa))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/rh/empresas/" + empresaB.getId() + "/licencas")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/rh/empresas/" + empresaB.getId() + "/relatorio-k-anonimato")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/rh/licencas/" + licencaB.getId() + "/revogar")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isForbidden());

        AtualizarEmpresaRequestDTO upd = AtualizarEmpresaRequestDTO.builder()
                .nome("Tentativa IDOR")
                .cnpj(empresaB.getCnpj())
                .build();
        mockMvc.perform(put("/api/rh/empresas/" + empresaB.getId())
                        .header("Authorization", "Bearer " + jwtRhA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(upd)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Deve obter e atualizar empresa atual validando 400 e CNPJ duplicado (422)")
    void deveObterEAtualizarEmpresaComValidacoes() throws Exception {
        mockMvc.perform(get("/api/rh/empresas/atual").header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(empresaA.getId()))
                .andExpect(jsonPath("$.nome").value("Empresa Alfa S.A."))
                .andExpect(jsonPath("$.cnpj").value(empresaA.getCnpj()));

        // 400 validação CNPJ inválido
        AtualizarEmpresaRequestDTO invalido = AtualizarEmpresaRequestDTO.builder()
                .nome("Empresa Alfa")
                .cnpj("123")
                .build();
        mockMvc.perform(put("/api/rh/empresas/" + empresaA.getId())
                        .header("Authorization", "Bearer " + jwtRhA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.cnpj").exists());

        // 422 CNPJ já pertencente à empresaB
        AtualizarEmpresaRequestDTO duplicado = AtualizarEmpresaRequestDTO.builder()
                .nome("Empresa Alfa")
                .cnpj(empresaB.getCnpj())
                .build();
        mockMvc.perform(put("/api/rh/empresas/" + empresaA.getId())
                        .header("Authorization", "Bearer " + jwtRhA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicado)))
                .andExpect(status().isUnprocessableEntity());

        // 200 atualização válida
        String novoCnpjDigits = String.format("%08d0001%02d",
                Math.abs(UUID.randomUUID().hashCode()) % 90000000 + 10000000,
                Math.abs(UUID.randomUUID().hashCode()) % 90 + 10);
        String novoCnpjFormatado = novoCnpjDigits.substring(0, 2) + "."
                + novoCnpjDigits.substring(2, 5) + "."
                + novoCnpjDigits.substring(5, 8) + "/"
                + novoCnpjDigits.substring(8, 12) + "-"
                + novoCnpjDigits.substring(12, 14);
        AtualizarEmpresaRequestDTO valido = AtualizarEmpresaRequestDTO.builder()
                .nome("Empresa Alfa Renovada")
                .cnpj(novoCnpjDigits)
                .build();
        mockMvc.perform(put("/api/rh/empresas/" + empresaA.getId())
                        .header("Authorization", "Bearer " + jwtRhA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valido)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Empresa Alfa Renovada"))
                .andExpect(jsonPath("$.cnpj").value(novoCnpjFormatado));
    }

    @Test
    @DisplayName("Deve executar fluxo completo de convite, listagem, reenvio, revogação, reativação, ativação MAE e K-Anonimato")
    void deveExecutarCicloCompletoLicencasEKAnonimato() throws Exception {
        // 1. Emitir convite (201)
        ConviteLicencaRequestDTO convite = ConviteLicencaRequestDTO.builder()
                .empresaId(empresaA.getId())
                .nomeColaboradora("Juliana Martins")
                .emailCorporativo("juliana@alfa.com.br")
                .departamento("Engenharia")
                .build();

        String respConvite = mockMvc.perform(post("/api/rh/licencas/convite")
                        .header("Authorization", "Bearer " + jwtRhA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(convite)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.maeId").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        String licencaId = objectMapper.readTree(respConvite).get("id").asText();
        String tokenConvite = objectMapper.readTree(respConvite).get("tokenConvite").asText();

        // Duplicado -> 422
        mockMvc.perform(post("/api/rh/licencas/convite")
                        .header("Authorization", "Bearer " + jwtRhA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(convite)))
                .andExpect(status().isUnprocessableEntity());

        // 2. Listar licenças (200)
        mockMvc.perform(get("/api/rh/empresas/" + empresaA.getId() + "/licencas")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(licencaId));

        // 3. Reenviar convite (200)
        mockMvc.perform(post("/api/rh/licencas/" + licencaId + "/reenviar")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDENTE"));

        // 4. Revogar (200) -> bloquear ativação por MAE (422) -> bloquear reenvio (422)
        mockMvc.perform(patch("/api/rh/licencas/" + licencaId + "/revogar")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOGADA"));

        AtivacaoLicencaRequestDTO ativDto = AtivacaoLicencaRequestDTO.builder()
                .tokenConvite(tokenConvite)
                .maeId(maeReal.getId())
                .build();
        mockMvc.perform(post("/api/rh/licencas/ativar")
                        .header("Authorization", "Bearer " + jwtMae)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ativDto)))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/rh/licencas/" + licencaId + "/reenviar")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isUnprocessableEntity());

        // 5. Reativar (volta para PENDENTE) -> ativar pela MAE (200) -> revogar -> reativar (volta para ATIVADA)
        mockMvc.perform(patch("/api/rh/licencas/" + licencaId + "/reativar")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDENTE"));

        mockMvc.perform(post("/api/rh/licencas/ativar")
                        .header("Authorization", "Bearer " + jwtMae)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ativDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVADA"));

        mockMvc.perform(patch("/api/rh/licencas/" + licencaId + "/revogar")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOGADA"));

        mockMvc.perform(patch("/api/rh/licencas/" + licencaId + "/reativar")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVADA"));

        // 6. K-Anonimato (1 ativa < 5 -> agrupada)
        mockMvc.perform(get("/api/rh/empresas/" + empresaA.getId() + "/relatorio-k-anonimato")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLicencasEmitidas").value(1))
                .andExpect(jsonPath("$.totalLicencasAtivadas").value(1))
                .andExpect(jsonPath("$.setoresElegiveis", hasSize(0)))
                .andExpect(jsonPath("$.indiceGeralAgrupadoKAnonimato.colaboradorasAtivas").value(1));

        // 7. 404 para licença inexistente
        mockMvc.perform(patch("/api/rh/licencas/licenca-inexistente/revogar")
                        .header("Authorization", "Bearer " + jwtRhA))
                .andExpect(status().isNotFound());
    }
}
