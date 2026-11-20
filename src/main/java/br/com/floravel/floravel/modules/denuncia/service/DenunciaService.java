package br.com.floravel.floravel.modules.denuncia.service;

import br.com.floravel.floravel.modules.denuncia.model.Denuncia;
import br.com.floravel.floravel.modules.denuncia.repository.DenunciaRepository;

import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.shared.util.CodigoPublicoUtil;
import br.com.floravel.floravel.modules.denuncia.dto.CriarDenunciaRequestDTO;
import br.com.floravel.floravel.modules.denuncia.dto.DenunciaResponseDTO;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DenunciaService {

    private static final int LIMITE_DISJUNTOR_SALA = 3;
    private static final int JANELA_MINUTOS_DISJUNTOR = 2;
    private static final int LIMITE_ALERTA_JANELA_CURTA = 3;

    private final DenunciaRepository denunciaRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public DenunciaResponseDTO registrarDenuncia(CriarDenunciaRequestDTO dto) {
        Usuario denunciante = usuarioRepository.findById(dto.getDenuncianteUsuarioId())
                .orElseThrow(() -> new RegraDeNegocioException("Usuário denunciante não encontrado."));

        String motivoNormalizado = dto.getMotivo().trim();
        int pesoSeveridade = calcularPesoSeveridade(motivoNormalizado);

        String codigoPublicoAlvo = CodigoPublicoUtil.normalizar(dto.getDenunciadoCodigoPublico());
        String denunciadoIdResolvido = (dto.getDenunciadoUsuarioId() != null && !dto.getDenunciadoUsuarioId().isBlank())
                ? dto.getDenunciadoUsuarioId().trim()
                : null;

        if (denunciadoIdResolvido == null && codigoPublicoAlvo != null) {
            denunciadoIdResolvido = usuarioRepository.findByCodigoPublico(codigoPublicoAlvo)
                    .map(Usuario::getId)
                    .orElse(null);
        }

        Denuncia denuncia = Denuncia.builder()
                .denunciante(denunciante)
                .denunciadoUsuarioId(denunciadoIdResolvido)
                .denunciadoCodigoPublico(codigoPublicoAlvo)
                .salaId(dto.getSalaId())
                .motivo(motivoNormalizado)
                .oQueFez(dto.getOQueFez().trim())
                .oQueSentiu(dto.getOQueSentiu().trim())
                .bloquearUsuario(dto.getBloquearUsuario() != null ? dto.getBloquearUsuario() : true)
                .status("PENDENTE")
                .build();

        Denuncia salva = denunciaRepository.save(denuncia);

        boolean disjuntorAcionado = false;
        String acaoDisjuntor = "NENHUMA";
        long incidencia7Dias = 0L;
        long incidencia30Dias = 0L;

        LocalDateTime agora = LocalDateTime.now();

        if (denunciadoIdResolvido != null && !denunciadoIdResolvido.isBlank()) {
            String alvoId = denunciadoIdResolvido;

            // 1. Velocity Checks (Janelas Deslizantes de 7 e 30 dias)
            incidencia7Dias = denunciaRepository.contarDenunciasContraUsuarioDesde(alvoId, agora.minusDays(7));
            incidencia30Dias = denunciaRepository.contarDenunciasContraUsuarioDesde(alvoId, agora.minusDays(30));

            if (incidencia7Dias >= LIMITE_ALERTA_JANELA_CURTA || pesoSeveridade == 5) {
                salva.setStatus("EM_ANALISE_PRIORITARIA");
            }

            // 2. Room Circuit Breaker (Disjuntor de Emergência em Sala Ao Vivo: >= 3 denúncias em <= 2 minutos)
            if (dto.getSalaId() != null && !dto.getSalaId().isBlank()) {
                long denunciantesDistintosNaSala = denunciaRepository.contarDenunciantesDistintosNaSalaNoIntervalo(
                        dto.getSalaId().trim(),
                        alvoId,
                        agora.minusMinutes(JANELA_MINUTOS_DISJUNTOR)
                );

                if (denunciantesDistintosNaSala >= LIMITE_DISJUNTOR_SALA) {
                    disjuntorAcionado = true;
                    Optional<Usuario> alvoOpt = usuarioRepository.findById(alvoId);
                    boolean alvoEhPsicologo = alvoOpt.isPresent() && alvoOpt.get().getTipoPerfil() == TipoPerfil.PSICOLOGO;

                    if (alvoEhPsicologo) {
                        acaoDisjuntor = "ALERTA_PLANTAO_PAUSA_SEGURA_E_BLOQUEIO_AGENDA";
                        salva.setStatus("DISJUNTOR_CRITICO_PSICOLOGO");
                    } else {
                        acaoDisjuntor = "CORTE_IMEDIATO_MIDIA_E_ISOLAMENTO_NEUTRO";
                        salva.setStatus("DISJUNTOR_MIDIA_CORTADA");
                    }
                }
            }

            salva = denunciaRepository.save(salva);
        }

        DenunciaResponseDTO response = DenunciaResponseDTO.fromEntity(salva);
        response.setPesoSeveridade(pesoSeveridade);
        response.setDisjuntorSalaAcionado(disjuntorAcionado);
        response.setAcaoDisjuntor(acaoDisjuntor);
        response.setIncidenciaUltimos7Dias(incidencia7Dias);
        response.setIncidenciaUltimos30Dias(incidencia30Dias);

        if (disjuntorAcionado) {
            response.setMensagemAcolhimento(
                    "Disjuntor de proteção em tempo real acionado: a transmissão do usuário reportado foi isolada preventivamente para proteger a roda."
            );
        }

        return response;
    }

    @Transactional(readOnly = true)
    public List<DenunciaResponseDTO> listarPorDenunciante(String usuarioId) {
        return denunciaRepository.findByDenuncianteId(usuarioId).stream()
                .map(DenunciaResponseDTO::fromEntity)
                .toList();
    }

    /**
     * Matchmaking Seguro: verifica se há bloqueio cruzado ativo entre o usuário que deseja entrar
     * e qualquer um dos participantes já confirmados na mesma roda de conversa.
     */
    @Transactional(readOnly = true)
    public void validarMatchmakingSeguro(String usuarioCandidatoId, List<String> usuariosPresentesIds) {
        if (usuarioCandidatoId == null || usuariosPresentesIds == null || usuariosPresentesIds.isEmpty()) {
            return;
        }
        for (String presenteId : usuariosPresentesIds) {
            if (presenteId != null && !presenteId.equals(usuarioCandidatoId)) {
                boolean bloqueado = denunciaRepository.existeBloqueioCruzadoEntreUsuarios(usuarioCandidatoId, presenteId);
                if (bloqueado) {
                    throw new RegraDeNegocioException(
                            "Para preservar o conforto e a segurança emocional de todas as participantes, recomendamos outro horário equivalente para este tema."
                    );
                }
            }
        }
    }

    public int calcularPesoSeveridade(String motivo) {
        if (motivo == null) return 1;
        String m = motivo.toLowerCase();
        if (m.contains("xingamento") || m.contains("assedio") || m.contains("antietica") || m.contains("sigilo") || m.contains("agressao")) {
            return 5;
        }
        if (m.contains("desrespeito") || m.contains("ofensivo") || m.contains("julgamento")) {
            return 3;
        }
        return 1;
    }
}
