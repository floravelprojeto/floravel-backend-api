package br.com.floravel.floravel.modules.rh.service;

import br.com.floravel.floravel.modules.rh.dto.*;
import br.com.floravel.floravel.modules.rh.exception.AcessoNegadoRhException;
import br.com.floravel.floravel.modules.rh.exception.EmpresaNaoEncontradaException;
import br.com.floravel.floravel.modules.rh.exception.LicencaNaoEncontradaException;
import br.com.floravel.floravel.modules.rh.model.Empresa;
import br.com.floravel.floravel.modules.rh.model.LicencaColaboradora;
import br.com.floravel.floravel.modules.rh.repository.EmpresaRepository;
import br.com.floravel.floravel.modules.rh.repository.LicencaColaboradoraRepository;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.shared.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RhCorporativoService {

    public static final int PARAMETRO_K_ANONIMATO = 5;

    private final LicencaColaboradoraRepository licencaRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;

    private void validarPropriedadeEmpresa(String targetEmpresaId, JwtService.JwtClaims claims) {
        if (claims == null) {
            return;
        }
        Usuario usuario = usuarioRepository.findById(claims.getUsuarioId())
                .orElseThrow(() -> new AcessoNegadoRhException("Usuário RH autenticado não encontrado."));
        if (usuario.getEmpresaId() == null || usuario.getEmpresaId().isBlank()
                || !usuario.getEmpresaId().equals(targetEmpresaId)) {
            throw new AcessoNegadoRhException("Acesso negado: você só pode acessar recursos da sua própria empresa.");
        }
    }

    private String formatarOuManterCnpj(String cnpjLimpo) {
        if (cnpjLimpo.matches("^\\d{14}$")) {
            return cnpjLimpo.substring(0, 2) + "."
                    + cnpjLimpo.substring(2, 5) + "."
                    + cnpjLimpo.substring(5, 8) + "/"
                    + cnpjLimpo.substring(8, 12) + "-"
                    + cnpjLimpo.substring(12, 14);
        }
        return cnpjLimpo;
    }

    @Transactional(readOnly = true)
    public EmpresaResponseDTO obterEmpresaAtual(JwtService.JwtClaims claims) {
        if (claims == null || claims.getUsuarioId() == null || claims.getUsuarioId().isBlank()) {
            throw new AcessoNegadoRhException("Sessão RH não identificada.");
        }
        Usuario usuario = usuarioRepository.findById(claims.getUsuarioId())
                .orElseThrow(() -> new AcessoNegadoRhException("Usuário RH autenticado não encontrado."));
        String empresaId = usuario.getEmpresaId();
        if (empresaId == null || empresaId.isBlank()) {
            throw new AcessoNegadoRhException("Usuário RH não possui empresa corporativa vinculada.");
        }
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> EmpresaNaoEncontradaException.porId(empresaId));
        return EmpresaResponseDTO.fromEntity(empresa);
    }

    @Transactional
    public EmpresaResponseDTO atualizarEmpresa(String empresaId, AtualizarEmpresaRequestDTO dto, JwtService.JwtClaims claims) {
        String idNormalizado = empresaId.trim();
        validarPropriedadeEmpresa(idNormalizado, claims);

        Empresa empresa = empresaRepository.findById(idNormalizado)
                .orElseThrow(() -> EmpresaNaoEncontradaException.porId(idNormalizado));

        String nomeNormalizado = dto.getNome().trim();
        String cnpjNormalizado = formatarOuManterCnpj(dto.getCnpj().trim());

        if (empresaRepository.existsByCnpjAndIdNot(cnpjNormalizado, idNormalizado)) {
            throw new RegraDeNegocioException("Já existe outra empresa cadastrada com este CNPJ.");
        }

        empresa.setNome(nomeNormalizado);
        empresa.setCnpj(cnpjNormalizado);
        Empresa salva = empresaRepository.save(empresa);
        return EmpresaResponseDTO.fromEntity(salva);
    }

    @Transactional(readOnly = true)
    public List<LicencaResponseDTO> listarLicencasPorEmpresa(String empresaId, JwtService.JwtClaims claims) {
        String idNormalizado = empresaId.trim();
        validarPropriedadeEmpresa(idNormalizado, claims);

        if (!empresaRepository.existsById(idNormalizado)) {
            throw EmpresaNaoEncontradaException.porId(idNormalizado);
        }

        return licencaRepository.findByEmpresaIdOrderByDataConviteDesc(idNormalizado).stream()
                .map(LicencaResponseDTO::fromEntity)
                .toList();
    }

    @Transactional
    public LicencaResponseDTO emitirConviteLicenca(ConviteLicencaRequestDTO dto) {
        return emitirConviteLicenca(dto, null);
    }

    @Transactional
    public LicencaResponseDTO emitirConviteLicenca(ConviteLicencaRequestDTO dto, JwtService.JwtClaims claims) {
        String emailCorp = dto.getEmailCorporativo().trim().toLowerCase();
        String empresaId = dto.getEmpresaId().trim();

        validarPropriedadeEmpresa(empresaId, claims);

        if (!empresaRepository.existsById(empresaId)) {
            throw EmpresaNaoEncontradaException.porId(empresaId);
        }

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
    public LicencaResponseDTO reenviarConviteLicenca(String licencaId, JwtService.JwtClaims claims) {
        LicencaColaboradora licenca = licencaRepository.findById(licencaId.trim())
                .orElseThrow(() -> LicencaNaoEncontradaException.porId(licencaId));

        validarPropriedadeEmpresa(licenca.getEmpresaId(), claims);

        if ("REVOGADA".equalsIgnoreCase(licenca.getStatus())) {
            throw new RegraDeNegocioException("Não é possível reenviar convite de uma licença revogada. Reative-a antes.");
        }
        if ("ATIVADA".equalsIgnoreCase(licenca.getStatus())) {
            throw new RegraDeNegocioException("Esta licença corporativa já foi ativada pela colaboradora.");
        }

        if (licenca.getTokenConvite() == null || licenca.getTokenConvite().isBlank()) {
            licenca.setTokenConvite("FLR-B2B-" + UUID.randomUUID());
            licenca = licencaRepository.save(licenca);
        }

        log.info("[RhCorporativoService] Convite corporativo reenviado para licença {} da empresa {}.",
                licenca.getId(), licenca.getEmpresaId());
        return LicencaResponseDTO.fromEntity(licenca);
    }

    @Transactional
    public LicencaResponseDTO revogarLicenca(String licencaId, JwtService.JwtClaims claims) {
        LicencaColaboradora licenca = licencaRepository.findById(licencaId.trim())
                .orElseThrow(() -> LicencaNaoEncontradaException.porId(licencaId));

        validarPropriedadeEmpresa(licenca.getEmpresaId(), claims);

        if ("REVOGADA".equalsIgnoreCase(licenca.getStatus())) {
            throw new RegraDeNegocioException("Esta licença já está revogada.");
        }

        licenca.setStatus("REVOGADA");
        LicencaColaboradora atualizada = licencaRepository.save(licenca);
        return LicencaResponseDTO.fromEntity(atualizada);
    }

    @Transactional
    public LicencaResponseDTO reativarLicenca(String licencaId, JwtService.JwtClaims claims) {
        LicencaColaboradora licenca = licencaRepository.findById(licencaId.trim())
                .orElseThrow(() -> LicencaNaoEncontradaException.porId(licencaId));

        validarPropriedadeEmpresa(licenca.getEmpresaId(), claims);

        if (!"REVOGADA".equalsIgnoreCase(licenca.getStatus())) {
            throw new RegraDeNegocioException("Somente licenças revogadas podem ser reativadas.");
        }

        boolean previamenteAtivada = (licenca.getMaeId() != null && !licenca.getMaeId().isBlank())
                || licenca.getDataAtivacao() != null;
        licenca.setStatus(previamenteAtivada ? "ATIVADA" : "PENDENTE");

        LicencaColaboradora atualizada = licencaRepository.save(licenca);
        return LicencaResponseDTO.fromEntity(atualizada);
    }

    @Transactional
    public LicencaResponseDTO ativarLicencaComPortabilidade(AtivacaoLicencaRequestDTO dto) {
        String token = dto.getTokenConvite().trim();
        LicencaColaboradora licenca = licencaRepository.findByTokenConvite(token)
                .orElseThrow(() -> new RegraDeNegocioException("Token de convite corporativo inválido ou expirado."));

        if ("REVOGADA".equalsIgnoreCase(licenca.getStatus())) {
            throw new RegraDeNegocioException("Esta licença corporativa foi revogada pela empresa.");
        }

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
        return gerarRelatorioAgregadoKAnonimato(empresaId, null);
    }

    @Transactional(readOnly = true)
    public RelatorioKAnonimatoResponseDTO gerarRelatorioAgregadoKAnonimato(String empresaId, JwtService.JwtClaims claims) {
        String idNormalizado = empresaId.trim();
        validarPropriedadeEmpresa(idNormalizado, claims);

        if (!empresaRepository.existsById(idNormalizado)) {
            throw EmpresaNaoEncontradaException.porId(idNormalizado);
        }

        List<LicencaColaboradora> todas = licencaRepository.findByEmpresaId(idNormalizado);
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
                .empresaId(idNormalizado)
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
