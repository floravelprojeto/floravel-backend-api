package br.com.floravel.floravel.modules.reuniao.service;

import br.com.floravel.floravel.modules.reuniao.dto.EstadoSalaResponseDTO;
import br.com.floravel.floravel.modules.reuniao.dto.MensagemSalaDTO;
import br.com.floravel.floravel.modules.reuniao.dto.ParticipanteSalaDTO;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class SalaReuniaoService {

    public static final String DEFAULT_SALA_ID = "default";
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final ConcurrentHashMap<String, RoomState> salas = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<SseEmitter>> emittersPorSala = new ConcurrentHashMap<>();
    private final ScheduledExecutorService heartbeatScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "floravel-sse-heartbeat");
        t.setDaemon(true);
        return t;
    });

    @PostConstruct
    void init() {
        heartbeatScheduler.scheduleAtFixedRate(this::enviarHeartbeats, 25, 25, TimeUnit.SECONDS);
    }

    @PreDestroy
    void shutdown() {
        heartbeatScheduler.shutdownNow();
        emittersPorSala.values().forEach(list -> list.forEach(SseEmitter::complete));
        emittersPorSala.clear();
    }

    public String normalizarSalaId(String salaId) {
        if (salaId == null || salaId.trim().isEmpty()) {
            return DEFAULT_SALA_ID;
        }
        return salaId.trim();
    }

    public String gerarJitsiRoomName(String salaId) {
        String normalizado = normalizarSalaId(salaId)
                .replaceAll("[^a-zA-Z0-9_-]", "-")
                .replaceAll("-{2,}", "-")
                .replaceAll("^-|-$", "");
        if (normalizado.isEmpty()) {
            normalizado = DEFAULT_SALA_ID;
        }
        return "floravel-acolhimento-" + normalizado;
    }

    public EstadoSalaResponseDTO obterEstado(String salaId) {
        String id = normalizarSalaId(salaId);
        RoomState room = salas.computeIfAbsent(id, this::criarSalaInicial);
        return toDTO(id, room);
    }

    public EstadoSalaResponseDTO entrar(String salaId, ParticipanteSalaDTO participante) {
        String id = normalizarSalaId(salaId);
        RoomState room = salas.computeIfAbsent(id, this::criarSalaInicial);

        String nome = participante != null && participante.getNome() != null && !participante.getNome().trim().isEmpty()
                ? participante.getNome().trim()
                : "Participante";
        String role = participante != null && participante.getRole() != null && !participante.getRole().trim().isEmpty()
                ? participante.getRole().trim().toUpperCase()
                : "MAE";
        String usuarioId = participante != null ? trimOrNull(participante.getUsuarioId()) : null;
        String perfilId = participante != null ? trimOrNull(participante.getPerfilId()) : null;

        ParticipanteSalaDTO novo = ParticipanteSalaDTO.builder()
                .usuarioId(usuarioId)
                .perfilId(perfilId)
                .nome(nome)
                .role(role)
                .conectadoEm(Instant.now().toString())
                .build();

        room.participantes.removeIf(p -> mesmoParticipante(p, novo));
        room.participantes.add(novo);

        EstadoSalaResponseDTO estado = toDTO(id, room);
        publicarEvento(id, "PARTICIPANT_JOINED", Map.of(
                "salaId", id,
                "participante", novo,
                "estado", estado
        ));
        return estado;
    }

    public EstadoSalaResponseDTO sair(String salaId, ParticipanteSalaDTO participante) {
        String id = normalizarSalaId(salaId);
        RoomState room = salas.computeIfAbsent(id, this::criarSalaInicial);

        ParticipanteSalaDTO alvo = ParticipanteSalaDTO.builder()
                .usuarioId(participante != null ? trimOrNull(participante.getUsuarioId()) : null)
                .perfilId(participante != null ? trimOrNull(participante.getPerfilId()) : null)
                .nome(participante != null ? trimOrNull(participante.getNome()) : null)
                .role(participante != null ? trimOrNull(participante.getRole()) : null)
                .build();

        List<ParticipanteSalaDTO> removidos = new ArrayList<>();
        room.participantes.removeIf(p -> {
            if (mesmoParticipante(p, alvo)) {
                removidos.add(p);
                return true;
            }
            return false;
        });

        EstadoSalaResponseDTO estado = toDTO(id, room);
        ParticipanteSalaDTO saiu = removidos.isEmpty() ? alvo : removidos.get(0);
        publicarEvento(id, "PARTICIPANT_LEFT", Map.of(
                "salaId", id,
                "participante", saiu,
                "estado", estado
        ));
        return estado;
    }

    public EstadoSalaResponseDTO atualizarStatus(String salaId, String novoStatus) {
        String id = normalizarSalaId(salaId);
        RoomState room = salas.computeIfAbsent(id, this::criarSalaInicial);
        String status = (novoStatus == null || novoStatus.trim().isEmpty()) ? "AO_VIVO" : novoStatus.trim().toUpperCase();
        room.statusSala.set(status);
        if ("AO_VIVO".equalsIgnoreCase(status)) {
            room.disjuntorAcionado.set(false);
            room.usuarioIsoladoDisjuntor.set(null);
        }
        EstadoSalaResponseDTO estado = toDTO(id, room);
        publicarEvento(id, "ROOM_STATUS_CHANGED", Map.of(
                "salaId", id,
                "statusSala", status,
                "estado", estado
        ));
        return estado;
    }

    public EstadoSalaResponseDTO enviarMensagem(String salaId, String remetente, String texto, boolean isHost) {
        String id = normalizarSalaId(salaId);
        RoomState room = salas.computeIfAbsent(id, this::criarSalaInicial);
        String textoLimpo = texto == null ? "" : texto.trim();
        String nomeRemetente = (remetente == null || remetente.trim().isEmpty()) ? "Participante" : remetente.trim();

        MensagemSalaDTO msg = null;
        if (!textoLimpo.isEmpty()) {
            String hora = LocalTime.now().format(TIME_FMT);
            msg = new MensagemSalaDTO("msg-" + System.currentTimeMillis(), nomeRemetente, textoLimpo, hora, isHost);
            room.mensagens.add(msg);
        }

        EstadoSalaResponseDTO estado = toDTO(id, room);
        if (msg != null) {
            publicarEvento(id, "CHAT_MESSAGE", Map.of(
                    "salaId", id,
                    "mensagem", msg,
                    "estado", estado
            ));
        }
        return estado;
    }

    public EstadoSalaResponseDTO acionarDisjuntor(String salaId, String alvo) {
        String id = normalizarSalaId(salaId);
        RoomState room = salas.computeIfAbsent(id, this::criarSalaInicial);
        String alvoLimpo = (alvo == null || alvo.trim().isEmpty()) ? "Participante em reunião" : alvo.trim();

        room.disjuntorAcionado.set(true);
        room.usuarioIsoladoDisjuntor.set(alvoLimpo);
        String hora = LocalTime.now().format(TIME_FMT);
        MensagemSalaDTO msg = new MensagemSalaDTO(
                "sys-" + System.currentTimeMillis(),
                "Escudo Florável (Disjuntor Automático)",
                "Proteção em tempo real: O áudio e vídeo de " + alvoLimpo + " foram pausados preventivamente para segurança emocional da roda.",
                hora,
                true
        );
        room.mensagens.add(msg);

        EstadoSalaResponseDTO estado = toDTO(id, room);
        publicarEvento(id, "DISJUNTOR_ACIONADO", Map.of(
                "salaId", id,
                "alvo", alvoLimpo,
                "mensagem", msg,
                "estado", estado
        ));
        return estado;
    }

    public SseEmitter inscreverEventos(String salaId) {
        String id = normalizarSalaId(salaId);
        SseEmitter emitter = new SseEmitter(0L);
        CopyOnWriteArrayList<SseEmitter> list = emittersPorSala.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>());
        list.add(emitter);

        Runnable cleanup = () -> list.remove(emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(() -> {
            cleanup.run();
            emitter.complete();
        });
        emitter.onError(ex -> cleanup.run());

        try {
            EstadoSalaResponseDTO estado = obterEstado(id);
            emitter.send(SseEmitter.event()
                    .name("CONNECTED")
                    .data(Map.of("salaId", id, "estado", estado), MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            cleanup.run();
            emitter.completeWithError(e);
        }

        return emitter;
    }

    private void publicarEvento(String salaId, String eventName, Object payload) {
        CopyOnWriteArrayList<SseEmitter> list = emittersPorSala.get(salaId);
        if (list == null || list.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event()
                        .name(eventName)
                        .data(payload, MediaType.APPLICATION_JSON));
            } catch (Exception ex) {
                list.remove(emitter);
                try {
                    emitter.complete();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void enviarHeartbeats() {
        emittersPorSala.forEach((salaId, list) -> {
            if (list.isEmpty()) return;
            for (SseEmitter emitter : list) {
                try {
                    emitter.send(SseEmitter.event().comment("heartbeat"));
                } catch (Exception ex) {
                    list.remove(emitter);
                }
            }
        });
    }

    private RoomState criarSalaInicial(String salaId) {
        RoomState state = new RoomState();
        state.mensagens.addAll(List.of(
                new MensagemSalaDTO("msg-1", "Dra. Helena Souza (Host)", "Bem-vindas ao nosso canal seguro, meninas. Fiquem à vontade para ligar a câmera ou apenas ouvir.", "19:02", true),
                new MensagemSalaDTO("msg-2", "Camila Rocha", "Boa noite! Muito bom estar aqui com vocês hoje.", "19:04", false),
                new MensagemSalaDTO("msg-3", "Beatriz Lima", "Essa semana foi difícil com o sono da bebê, precisava muito dessa roda.", "19:06", false)
        ));
        return state;
    }

    private EstadoSalaResponseDTO toDTO(String salaId, RoomState room) {
        return EstadoSalaResponseDTO.builder()
                .salaId(salaId)
                .jitsiRoomName(gerarJitsiRoomName(salaId))
                .statusSala(room.statusSala.get())
                .disjuntorAcionado(room.disjuntorAcionado.get())
                .usuarioIsoladoDisjuntor(room.usuarioIsoladoDisjuntor.get())
                .participantes(List.copyOf(room.participantes))
                .mensagens(List.copyOf(room.mensagens))
                .build();
    }

    private boolean mesmoParticipante(ParticipanteSalaDTO a, ParticipanteSalaDTO b) {
        if (a == null || b == null) return false;
        if (a.getUsuarioId() != null && b.getUsuarioId() != null && a.getUsuarioId().equals(b.getUsuarioId())) {
            return true;
        }
        if (a.getPerfilId() != null && b.getPerfilId() != null && a.getPerfilId().equals(b.getPerfilId())) {
            return true;
        }
        return a.getNome() != null && b.getNome() != null && a.getNome().equalsIgnoreCase(b.getNome());
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static final class RoomState {
        final AtomicReference<String> statusSala = new AtomicReference<>("PRONTA");
        final AtomicBoolean disjuntorAcionado = new AtomicBoolean(false);
        final AtomicReference<String> usuarioIsoladoDisjuntor = new AtomicReference<>(null);
        final CopyOnWriteArrayList<ParticipanteSalaDTO> participantes = new CopyOnWriteArrayList<>();
        final CopyOnWriteArrayList<MensagemSalaDTO> mensagens = new CopyOnWriteArrayList<>();
    }
}
