package br.com.floravel.floravel.domain.psicologo;

import br.com.floravel.floravel.common.exception.RegraDeNegocioException;
import br.com.floravel.floravel.domain.mae.exception.EmailJaCadastradoException;
import br.com.floravel.floravel.domain.psicologo.dto.CadastroPsicologoRequestDTO;
import br.com.floravel.floravel.domain.psicologo.dto.PsicologoResponseDTO;
import br.com.floravel.floravel.domain.usuario.TipoPerfil;
import br.com.floravel.floravel.domain.usuario.Usuario;
import br.com.floravel.floravel.domain.usuario.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PsicologoService {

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
}
