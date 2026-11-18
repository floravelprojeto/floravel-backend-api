package br.com.floravel.floravel.domain.rh;

import br.com.floravel.floravel.common.exception.RegraDeNegocioException;
import br.com.floravel.floravel.domain.rh.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RhCorporativoService {

    public static final int PARAMETRO_K_ANONIMATO = 5;

    private final LicencaColaboradoraRepository licencaRepository;

    @Transactional
    public LicencaResponseDTO emitirConviteLicenca(ConviteLicencaRequestDTO dto) {
        String emailCorp = dto.getEmailCorporativo().trim().toLowerCase();
        String empresaId = dto.getEmpresaId().trim();

        if (licencaRepository.existsByEmpresaIdAndEmailCorporativo(empresaId, emailCorp)) {
            throw new RegraDeNegocioException("Já existe uma licença emitida para este e-mail corporativo na empresa.");
        }

        String tokenSeguro = "FLR-B2B-" + UUID.randomUUID();

        LicencaColaboradora licenca = LicencaColaboradora.builder()
                .empresaId(empresaId)
                .nomeColaboradora(dto.getNomeColaboradora().trim())
                .emailCorporativo(emailCorp)
                .departamento(dto.getDepartamento().trim())
                .status("PENDENTE")
                .tokenConvite(tokenSeguro)
                .build();

        LicencaColaboradora salva = licencaRepository.save(licenca);
        return LicencaResponseDTO.fromEntity(salva);
    }

    @Transactional
    public LicencaResponseDTO ativarLicencaComPortabilidade(AtivacaoLicencaRequestDTO dto) {
        String token = dto.getTokenConvite().trim();
        LicencaColaboradora licenca = licencaRepository.findByTokenConvite(token)
                .orElseThrow(() -> new RegraDeNegocioException("Token de convite corporativo inválido ou expirado."));

        if ("ATIVADA".equalsIgnoreCase(licenca.getStatus())) {
            throw new RegraDeNegocioException("Esta licença corporativa já foi ativada anteriormente.");
        }

        licenca.setStatus("ATIVADA");
        licenca.setMaeId(dto.getMaeId().trim());
        licenca.setDataAtivacao(LocalDateTime.now());

        LicencaColaboradora atualizada = licencaRepository.save(licenca);
        return LicencaResponseDTO.fromEntity(atualizada);
    }

    /**
     * Motor Estatístico de K-Anonimato (K >= 5) e Muralha de Fogo LGPD.
     * Departamentos com menos de 5 colaboradoras ativas jamais são expostos isoladamente,
     * sendo agrupados no Índice Geral da Empresa para evitar identificação por eliminação.
     */
    @Transactional(readOnly = true)
    public RelatorioKAnonimatoResponseDTO gerarRelatorioAgregadoKAnonimato(String empresaId) {
        List<LicencaColaboradora> todas = licencaRepository.findByEmpresaId(empresaId);
        long totalEmitidas = todas.size();

        List<LicencaColaboradora> ativadas = todas.stream()
                .filter(l -> "ATIVADA".equalsIgnoreCase(l.getStatus()))
                .toList();

        long totalAtivadas = ativadas.size();
        double taxaAdesao = totalEmitidas > 0
                ? Math.round(((double) totalAtivadas / totalEmitidas) * 1000.0) / 10.0
                : 0.0;

        Map<String, Long> contagemPorSetor = ativadas.stream()
                .collect(Collectors.groupingBy(LicencaColaboradora::getDepartamento, LinkedHashMap::new, Collectors.counting()));

        List<SetorAgregadoDTO> setoresElegiveis = new ArrayList<>();
        long acumuladoKAnonimato = 0L;

        for (Map.Entry<String, Long> entry : contagemPorSetor.entrySet()) {
            if (entry.getValue() >= PARAMETRO_K_ANONIMATO) {
                setoresElegiveis.add(SetorAgregadoDTO.builder()
                        .nomeSetor(entry.getKey())
                        .colaboradorasAtivas(entry.getValue())
                        .agrupadoPorKAnonimato(false)
                        .build());
            } else {
                acumuladoKAnonimato += entry.getValue();
            }
        }

        SetorAgregadoDTO indiceGeral = SetorAgregadoDTO.builder()
                .nomeSetor("Índice Geral da Empresa (Setores Agrupados por K-Anonimato < 5)")
                .colaboradorasAtivas(acumuladoKAnonimato)
                .agrupadoPorKAnonimato(true)
                .build();

        return RelatorioKAnonimatoResponseDTO.builder()
                .empresaId(empresaId)
                .parametroKMinimo(PARAMETRO_K_ANONIMATO)
                .totalLicencasEmitidas(totalEmitidas)
                .totalLicencasAtivadas(totalAtivadas)
                .taxaAdesaoPercentual(taxaAdesao)
                .setoresElegiveis(setoresElegiveis)
                .indiceGeralAgrupadoKAnonimato(indiceGeral)
                .diretrizCompliance("Muralha de Fogo & K-Anonimato (K >= 5): Nenhum dado clínico, nota de Edimburgo ou agendamento individual é acessível ao RH.")
                .build();
    }
}
