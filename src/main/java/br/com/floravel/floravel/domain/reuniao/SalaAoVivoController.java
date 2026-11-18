package br.com.floravel.floravel.domain.reuniao;

import lombok.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@RestController
@RequestMapping("/api/sala-ao-vivo")
public class SalaAoVivoController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final AtomicReference<String> statusSala = new AtomicReference<>("PRONTA");
    private final AtomicBoolean disjuntorAcionado = new AtomicBoolean(false);
    private final AtomicReference<String> usuarioIsoladoDisjuntor = new AtomicReference<>(null);
    private final List<MensagemSalaDTO> mensagens = new CopyOnWriteArrayList<>(List.of(
            new MensagemSalaDTO("msg-1", "Dra. Helena Souza (Host)", "Bem-vindas ao nosso canal seguro, meninas. Fiquem à vontade para ligar a câmera ou apenas ouvir.", "19:02", true),
            new MensagemSalaDTO("msg-2", "Camila Rocha", "Boa noite! Muito bom estar aqui com vocês hoje.", "19:04", false),
            new MensagemSalaDTO("msg-3", "Beatriz Lima", "Essa semana foi difícil com o sono da bebê, precisava muito dessa roda.", "19:06", false)
    ));

    @GetMapping("/estado")
    public ResponseEntity<EstadoSalaResponseDTO> obterEstado() {
        return ResponseEntity.ok(EstadoSalaResponseDTO.builder()
                .statusSala(statusSala.get())
                .disjuntorAcionado(disjuntorAcionado.get())
                .usuarioIsoladoDisjuntor(usuarioIsoladoDisjuntor.get())
                .mensagens(mensagens)
                .build());
    }

    @PostMapping("/status")
    public ResponseEntity<EstadoSalaResponseDTO> atualizarStatus(@RequestBody Map<String, String> payload) {
        String novoStatus = payload.getOrDefault("status", "AO_VIVO");
        statusSala.set(novoStatus);
        if ("AO_VIVO".equalsIgnoreCase(novoStatus)) {
            disjuntorAcionado.set(false);
            usuarioIsoladoDisjuntor.set(null);
        }
        return obterEstado();
    }

    @PostMapping("/mensagens")
    public ResponseEntity<EstadoSalaResponseDTO> enviarMensagem(@RequestBody Map<String, Object> payload) {
        String remetente = String.valueOf(payload.getOrDefault("remetente", "Participante"));
        String texto = String.valueOf(payload.getOrDefault("texto", "")).trim();
        boolean isHost = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("isHost", false)));

        if (!texto.isEmpty()) {
            String hora = LocalTime.now().format(TIME_FMT);
            mensagens.add(new MensagemSalaDTO("msg-" + System.currentTimeMillis(), remetente, texto, hora, isHost));
        }
        return obterEstado();
    }

    @PostMapping("/disjuntor")
    public ResponseEntity<EstadoSalaResponseDTO> acionarDisjuntor(@RequestBody Map<String, String> payload) {
        String alvo = payload.getOrDefault("alvo", "Participante em reunião");
        disjuntorAcionado.set(true);
        usuarioIsoladoDisjuntor.set(alvo);
        String hora = LocalTime.now().format(TIME_FMT);
        mensagens.add(new MensagemSalaDTO(
                "sys-" + System.currentTimeMillis(),
                "Escudo Florável (Disjuntor Automático)",
                "Proteção em tempo real: O áudio e vídeo de " + alvo + " foram pausados preventivamente para segurança emocional da roda.",
                hora,
                true
        ));
        return obterEstado();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MensagemSalaDTO {
        private String id;
        private String sender;
        private String text;
        private String time;
        private boolean isHost;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EstadoSalaResponseDTO {
        private String statusSala;
        private boolean disjuntorAcionado;
        private String usuarioIsoladoDisjuntor;
        private List<MensagemSalaDTO> mensagens;
    }
}
