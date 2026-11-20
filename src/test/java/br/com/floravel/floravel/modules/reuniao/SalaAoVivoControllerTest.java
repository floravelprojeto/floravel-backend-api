package br.com.floravel.floravel.modules.reuniao;

import br.com.floravel.floravel.modules.reuniao.dto.EstadoSalaResponseDTO;
import br.com.floravel.floravel.modules.reuniao.dto.ParticipanteSalaDTO;
import br.com.floravel.floravel.modules.reuniao.service.SalaReuniaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SalaAoVivoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SalaReuniaoService salaReuniaoService;

    @Test
    void deveIsolarEstadoPorSalaEGerarNomeJitsi() throws Exception {
        mockMvc.perform(post("/api/sala-ao-vivo/roda-primeiros-meses/entrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuarioId": "usr-mae-1",
                                  "nome": "Mariana Silva",
                                  "role": "MAE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salaId").value("roda-primeiros-meses"))
                .andExpect(jsonPath("$.jitsiRoomName").value("floravel-acolhimento-roda-primeiros-meses"))
                .andExpect(jsonPath("$.participantes", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.participantes[?(@.nome=='Mariana Silva')]").exists());

        mockMvc.perform(get("/api/sala-ao-vivo/outra-sala-isolada/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salaId").value("outra-sala-isolada"))
                .andExpect(jsonPath("$.jitsiRoomName").value("floravel-acolhimento-outra-sala-isolada"))
                .andExpect(jsonPath("$.participantes", hasSize(0)));
    }

    @Test
    void devePermitirSairStatusMensagemEDisjuntorNaSala() throws Exception {
        String sala = "sala-teste-ciclo-" + System.nanoTime();

        salaReuniaoService.entrar(sala, ParticipanteSalaDTO.builder()
                .usuarioId("u-1")
                .nome("Ana Paula")
                .role("MAE")
                .build());

        mockMvc.perform(post("/api/sala-ao-vivo/" + sala + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"AO_VIVO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusSala").value("AO_VIVO"));

        mockMvc.perform(post("/api/sala-ao-vivo/" + sala + "/mensagens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remetente\":\"Dra. Helena\",\"texto\":\"Acolhimento iniciado\",\"isHost\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagens[?(@.text=='Acolhimento iniciado')]").exists());

        mockMvc.perform(post("/api/sala-ao-vivo/" + sala + "/disjuntor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alvo\":\"Participante Ruidosa\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disjuntorAcionado").value(true))
                .andExpect(jsonPath("$.usuarioIsoladoDisjuntor").value("Participante Ruidosa"));

        mockMvc.perform(post("/api/sala-ao-vivo/" + sala + "/sair")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":\"u-1\",\"nome\":\"Ana Paula\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participantes[?(@.usuarioId=='u-1')]").doesNotExist());
    }

    @Test
    void deveManterRotasLegadasEDelegarParaDefault() throws Exception {
        mockMvc.perform(get("/api/sala-ao-vivo/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salaId").value("default"))
                .andExpect(jsonPath("$.jitsiRoomName").value("floravel-acolhimento-default"));
    }

    @Test
    void deveAbrirStreamSseComEventoConnected() throws Exception {
        String sala = "sala-sse-" + System.nanoTime();
        MvcResult result = mockMvc.perform(get("/api/sala-ao-vivo/" + sala + "/eventos")
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(request().asyncStarted())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertTrue(body.contains("event:CONNECTED"), "Deve emitir evento CONNECTED no stream SSE");
        assertTrue(body.contains(sala), "Deve conter o salaId no payload inicial");

        EstadoSalaResponseDTO estado = salaReuniaoService.obterEstado(sala);
        assertEquals("floravel-acolhimento-" + sala, estado.getJitsiRoomName());
    }
}
