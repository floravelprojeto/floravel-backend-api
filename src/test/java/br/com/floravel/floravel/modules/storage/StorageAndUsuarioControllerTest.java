package br.com.floravel.floravel.modules.storage;

import br.com.floravel.floravel.modules.psicologo.model.Psicologo;
import br.com.floravel.floravel.modules.psicologo.repository.PsicologoRepository;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "floravel.storage.bucket=floravel-test-bucket",
        "floravel.storage.region=us-east-1",
        "floravel.storage.endpoint=https://r2-test.example.invalid",
        "floravel.storage.public-base-url=https://cdn.floravel.test",
        "floravel.storage.access-key=TESTKEYEXAMPLE",
        "floravel.storage.secret-key=TESTSECRETEXAMPLE",
        "floravel.storage.path-style-access=true"
})
@Transactional
class StorageAndUsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PsicologoRepository psicologoRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void deveExigirAutenticacaoNosEndpointsDeUsuarioEStorage() throws Exception {
        mockMvc.perform(get("/api/usuarios/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/usuarios/me/foto/presigned-url")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"foto.jpg\",\"contentType\":\"image/jpeg\",\"fileSizeBytes\":1024}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/storage/presigned-url")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"foto.jpg\",\"contentType\":\"image/jpeg\",\"fileSizeBytes\":1024}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/api/usuarios/me/foto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fotoUrl\":\"https://cdn.floravel.test/avatar.jpg\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveGerarPresignedUrlEValidarMimeETamanho() throws Exception {
        Usuario mae = usuarioRepository.save(Usuario.builder()
                .nome("Mariana Teste")
                .email("mariana-" + UUID.randomUUID() + "@floravel.test")
                .senha("hash")
                .tipoPerfil(TipoPerfil.MAE)
                .emailVerificado(true)
                .build());

        String token = jwtService.gerarToken(mae.getId(), mae.getId(), mae.getEmail(), "MAE");

        mockMvc.perform(post("/api/usuarios/me/foto/presigned-url")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"Meu Avatar.PNG\",\"contentType\":\"image/png\",\"fileSizeBytes\":2048}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uploadUrl", containsString("https://r2-test.example.invalid/floravel-test-bucket/perfis/")))
                .andExpect(jsonPath("$.publicUrl", startsWith("https://cdn.floravel.test/perfis/" + mae.getId() + "/")))
                .andExpect(jsonPath("$.objectKey", startsWith("perfis/" + mae.getId() + "/")))
                .andExpect(jsonPath("$.expiresInSeconds").value(300))
                .andExpect(jsonPath("$.method").value("PUT"))
                .andExpect(jsonPath("$.requiredHeaders['Content-Type']").value("image/png"));

        mockMvc.perform(post("/api/storage/presigned-url")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"doc.pdf\",\"contentType\":\"application/pdf\",\"fileSizeBytes\":1024}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/usuarios/me/foto/presigned-url")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"grande.jpg\",\"contentType\":\"image/jpeg\",\"fileSizeBytes\":6000000}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void devePersistirFotoNoUsuarioESincronizarPsicologo() throws Exception {
        String email = "psi-" + UUID.randomUUID() + "@floravel.test";
        Usuario psiUser = usuarioRepository.save(Usuario.builder()
                .nome("Dra. Helena Teste")
                .email(email)
                .senha("hash")
                .tipoPerfil(TipoPerfil.PSICOLOGO)
                .emailVerificado(true)
                .build());

        Psicologo psi = psicologoRepository.save(Psicologo.builder()
                .usuario(psiUser)
                .crp("06/" + (100000 + (int) (Math.random() * 899999)))
                .especialidade("Psicologia Perinatal")
                .build());

        String token = jwtService.gerarToken(psiUser.getId(), psi.getId(), email, "PSICOLOGO");
        String novaUrl = "https://cdn.floravel.test/perfis/" + psiUser.getId() + "/retrato.webp";

        mockMvc.perform(patch("/api/usuarios/me/foto")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fotoUrl\":\"" + novaUrl + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuarioId").value(psiUser.getId()))
                .andExpect(jsonPath("$.fotoUrl").value(novaUrl));

        mockMvc.perform(get("/api/usuarios/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuarioId").value(psiUser.getId()))
                .andExpect(jsonPath("$.perfilId").value(psi.getId()))
                .andExpect(jsonPath("$.tipoPerfil").value("PSICOLOGO"))
                .andExpect(jsonPath("$.fotoUrl").value(novaUrl));

        Psicologo atualizado = psicologoRepository.findById(psi.getId()).orElseThrow();
        assertEquals(novaUrl, atualizado.getFotoUrl());

        mockMvc.perform(patch("/api/usuarios/me/foto")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fotoUrl\":\"data:image/png;base64,AAAA\"}"))
                .andExpect(status().isBadRequest());
    }
}
