package br.com.floravel.floravel.modules.reuniao.controller;

import br.com.floravel.floravel.modules.reuniao.dto.EstadoSalaResponseDTO;
import br.com.floravel.floravel.modules.reuniao.dto.ParticipanteSalaDTO;
import br.com.floravel.floravel.modules.reuniao.service.SalaReuniaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/sala-ao-vivo")
@RequiredArgsConstructor
public class SalaAoVivoController {

    private final SalaReuniaoService salaReuniaoService;

    @GetMapping(value = "/{salaId}/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter inscreverEventos(@PathVariable String salaId) {
        return salaReuniaoService.inscreverEventos(salaId);
    }

    @GetMapping("/{salaId}/estado")
    public ResponseEntity<EstadoSalaResponseDTO> obterEstadoPorSala(@PathVariable String salaId) {
        return ResponseEntity.ok(salaReuniaoService.obterEstado(salaId));
    }

    @PostMapping("/{salaId}/entrar")
    public ResponseEntity<EstadoSalaResponseDTO> entrarNaSala(
            @PathVariable String salaId,
            @RequestBody(required = false) ParticipanteSalaDTO participante) {
        return ResponseEntity.ok(salaReuniaoService.entrar(salaId, participante));
    }

    @PostMapping("/{salaId}/sair")
    public ResponseEntity<EstadoSalaResponseDTO> sairDaSala(
            @PathVariable String salaId,
            @RequestBody(required = false) ParticipanteSalaDTO participante) {
        return ResponseEntity.ok(salaReuniaoService.sair(salaId, participante));
    }

    @PostMapping("/{salaId}/status")
    public ResponseEntity<EstadoSalaResponseDTO> atualizarStatusPorSala(
            @PathVariable String salaId,
            @RequestBody Map<String, String> payload) {
        String novoStatus = payload != null ? payload.getOrDefault("status", "AO_VIVO") : "AO_VIVO";
        return ResponseEntity.ok(salaReuniaoService.atualizarStatus(salaId, novoStatus));
    }

    @PostMapping("/{salaId}/mensagens")
    public ResponseEntity<EstadoSalaResponseDTO> enviarMensagemPorSala(
            @PathVariable String salaId,
            @RequestBody Map<String, Object> payload) {
        String remetente = payload != null ? String.valueOf(payload.getOrDefault("remetente", "Participante")) : "Participante";
        String texto = payload != null ? String.valueOf(payload.getOrDefault("texto", "")) : "";
        boolean isHost = payload != null && Boolean.parseBoolean(String.valueOf(payload.getOrDefault("isHost", false)));
        return ResponseEntity.ok(salaReuniaoService.enviarMensagem(salaId, remetente, texto, isHost));
    }

    @PostMapping("/{salaId}/disjuntor")
    public ResponseEntity<EstadoSalaResponseDTO> acionarDisjuntorPorSala(
            @PathVariable String salaId,
            @RequestBody(required = false) Map<String, String> payload) {
        String alvo = payload != null ? payload.getOrDefault("alvo", "Participante em reunião") : "Participante em reunião";
        return ResponseEntity.ok(salaReuniaoService.acionarDisjuntor(salaId, alvo));
    }

    // Rotas legadas delegando para a sala "default"
    @GetMapping("/estado")
    public ResponseEntity<EstadoSalaResponseDTO> obterEstado() {
        return obterEstadoPorSala(SalaReuniaoService.DEFAULT_SALA_ID);
    }

    @PostMapping("/status")
    public ResponseEntity<EstadoSalaResponseDTO> atualizarStatus(@RequestBody Map<String, String> payload) {
        return atualizarStatusPorSala(SalaReuniaoService.DEFAULT_SALA_ID, payload);
    }

    @PostMapping("/mensagens")
    public ResponseEntity<EstadoSalaResponseDTO> enviarMensagem(@RequestBody Map<String, Object> payload) {
        return enviarMensagemPorSala(SalaReuniaoService.DEFAULT_SALA_ID, payload);
    }

    @PostMapping("/disjuntor")
    public ResponseEntity<EstadoSalaResponseDTO> acionarDisjuntor(@RequestBody(required = false) Map<String, String> payload) {
        return acionarDisjuntorPorSala(SalaReuniaoService.DEFAULT_SALA_ID, payload);
    }
}
