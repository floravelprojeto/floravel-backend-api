package br.com.floravel.floravel.modules.psicologo.service;

import br.com.floravel.floravel.modules.psicologo.model.Psicologo;
import br.com.floravel.floravel.modules.psicologo.repository.PsicologoRepository;

import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.modules.mae.exception.EmailJaCadastradoException;
import br.com.floravel.floravel.modules.psicologo.dto.AgendaPsicologoDTO;
import br.com.floravel.floravel.modules.psicologo.dto.AtualizarPsicologoRequestDTO;
import br.com.floravel.floravel.modules.psicologo.dto.CadastroPsicologoRequestDTO;
import br.com.floravel.floravel.modules.psicologo.dto.PsicologoResponseDTO;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PsicologoService {

    private static final List<String> DIAS_PADRAO = List.of("Segunda", "Quarta", "Sexta");
    private static final List<String> HORARIOS_PADRAO = List.of("09:00", "14:30", "16:00", "18:30");

    private final PsicologoRepository psicologoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public PsicologoResponseDTO cadastrarPsicologo(CadastroPsicologoRequestDTO dto) {
        String emailNormalizado = dto.getEmail().trim().toLowerCase();
        String crpNormalizado = dto.getCrp().trim();

        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new EmailJaCadastradoException(emailNormalizado);
        }

        if (psicologoRepository.existsByCrp(crpNormalizado)) {
            throw new RegraDeNegocioException("Já existe uma psicóloga credenciada com o registro CRP: " + crpNormalizado);
        }

        Usuario usuario = Usuario.builder()
                .nome(dto.getNome().trim())
                .email(emailNormalizado)
                .senha(passwordEncoder.encode(dto.getSenha()))
                .telefone(dto.getTelefone() != null ? dto.getTelefone().trim() : null)
                .cidade(dto.getCidade() != null ? dto.getCidade().trim() : null)
                .estado(dto.getEstado() != null ? dto.getEstado().trim() : null)
                .fotoUrl(dto.getFotoUrl() != null ? dto.getFotoUrl().trim() : null)
                .tipoPerfil(TipoPerfil.PSICOLOGO)
                .emailVerificado(true)
                .build();

        Psicologo psicologo = Psicologo.builder()
                .usuario(usuario)
                .crp(crpNormalizado)
                .fotoUrl(dto.getFotoUrl() != null ? dto.getFotoUrl().trim() : null)
                .biografia(dto.getBiografia() != null ? dto.getBiografia().trim() : null)
                .especialidade(dto.getEspecialidade() != null ? dto.getEspecialidade().trim() : "Psicologia Perinatal")
                .abordagem(dto.getAbordagem() != null ? dto.getAbordagem().trim() : "Escuta Acolhedora")
                .graduacoes(dto.getGraduacoes() != null ? new ArrayList<>(dto.getGraduacoes()) : new ArrayList<>())
                .diasDisponiveis(new ArrayList<>(DIAS_PADRAO))
                .horariosDisponiveis(new ArrayList<>(HORARIOS_PADRAO))
                .duracaoSessaoMinutos(50)
                .recorrenciaSemanal(true)
                .modalidadeVaga("Fundo Solidário Florável (Gratuito) & Valor Social")
                .medalhasConquistadas(new ArrayList<>(List.of("estrela-nascente")))
                .patenteDestaque("estrela-nascente")
                .valorConsulta(dto.getValorConsulta() != null ? dto.getValorConsulta() : new BigDecimal("80.00"))
                .build();

        Psicologo salva = psicologoRepository.save(psicologo);
        return PsicologoResponseDTO.fromEntity(salva);
    }

    @Transactional(readOnly = true)
    public List<PsicologoResponseDTO> listarTodas() {
        return psicologoRepository.findAll().stream()
                .map(PsicologoResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PsicologoResponseDTO buscarPorId(String id) {
        Psicologo psicologo = psicologoRepository.findById(id)
                .orElseThrow(() -> new RegraDeNegocioException("Psicóloga não encontrada para o ID: " + id));
        return PsicologoResponseDTO.fromEntity(psicologo);
    }

    @Transactional(readOnly = true)
    public PsicologoResponseDTO buscarPorEmail(String email) {
        String emailNormalizado = email.trim().toLowerCase();
        Psicologo psicologo = psicologoRepository.findByUsuarioEmail(emailNormalizado)
                .orElseThrow(() -> new RegraDeNegocioException("Psicóloga não encontrada para o e-mail: " + emailNormalizado));
        return PsicologoResponseDTO.fromEntity(psicologo);
    }

    @Transactional
    public PsicologoResponseDTO atualizarPerfil(String id, AtualizarPsicologoRequestDTO dto) {
        Psicologo psicologo = psicologoRepository.findById(id)
                .orElseThrow(() -> new RegraDeNegocioException("Psicóloga não encontrada para o ID: " + id));
        Usuario usuario = psicologo.getUsuario();

        if (dto.getNome() != null && !dto.getNome().isBlank() && usuario != null) {
            usuario.setNome(dto.getNome().trim());
        }
        if (dto.getTelefone() != null && usuario != null) {
            usuario.setTelefone(dto.getTelefone().trim());
        }
        if (dto.getCidade() != null && usuario != null) {
            usuario.setCidade(dto.getCidade().trim());
        }
        if (dto.getEstado() != null && usuario != null) {
            usuario.setEstado(dto.getEstado().trim());
        }
        if (dto.getFotoUrl() != null && !dto.getFotoUrl().isBlank()) {
            psicologo.setFotoUrl(dto.getFotoUrl().trim());
            if (usuario != null) usuario.setFotoUrl(dto.getFotoUrl().trim());
        }
        if (dto.getBiografia() != null) {
            psicologo.setBiografia(dto.getBiografia().trim());
        }
        if (dto.getEspecialidade() != null) {
            psicologo.setEspecialidade(dto.getEspecialidade().trim());
        }
        if (dto.getAbordagem() != null) {
            psicologo.setAbordagem(dto.getAbordagem().trim());
        }
        if (dto.getValorConsulta() != null) {
            psicologo.setValorConsulta(dto.getValorConsulta());
        }
        if (dto.getGraduacoes() != null) {
            psicologo.setGraduacoes(new ArrayList<>(dto.getGraduacoes()));
        }
        if (dto.getMedalhasConquistadas() != null) {
            psicologo.setMedalhasConquistadas(new ArrayList<>(dto.getMedalhasConquistadas()));
        }
        if (dto.getPatenteDestaque() != null) {
            psicologo.setPatenteDestaque(dto.getPatenteDestaque().trim());
        }

        return PsicologoResponseDTO.fromEntity(psicologoRepository.save(psicologo));
    }

    @Transactional(readOnly = true)
    public AgendaPsicologoDTO buscarAgenda(String id) {
        Psicologo psicologo = psicologoRepository.findById(id)
                .orElseThrow(() -> new RegraDeNegocioException("Psicóloga não encontrada para o ID: " + id));
        return AgendaPsicologoDTO.fromEntity(psicologo);
    }

    @Transactional
    public AgendaPsicologoDTO atualizarAgenda(String id, AgendaPsicologoDTO dto) {
        Psicologo psicologo = psicologoRepository.findById(id)
                .orElseThrow(() -> new RegraDeNegocioException("Psicóloga não encontrada para o ID: " + id));

        if (dto.getDiasDisponiveis() != null) {
            psicologo.setDiasDisponiveis(new ArrayList<>(dto.getDiasDisponiveis()));
        }
        if (dto.getHorariosDisponiveis() != null) {
            psicologo.setHorariosDisponiveis(dto.getHorariosDisponiveis().stream().sorted().distinct().toList());
        }
        if (dto.getDuracaoSessaoMinutos() != null && dto.getDuracaoSessaoMinutos() > 0) {
            psicologo.setDuracaoSessaoMinutos(dto.getDuracaoSessaoMinutos());
        }
        if (dto.getRecorrenciaSemanal() != null) {
            psicologo.setRecorrenciaSemanal(dto.getRecorrenciaSemanal());
        }
        if (dto.getModalidadeVaga() != null) {
            psicologo.setModalidadeVaga(dto.getModalidadeVaga().trim());
        }

        return AgendaPsicologoDTO.fromEntity(psicologoRepository.save(psicologo));
    }
}
