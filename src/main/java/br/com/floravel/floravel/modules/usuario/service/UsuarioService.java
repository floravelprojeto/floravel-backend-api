package br.com.floravel.floravel.modules.usuario.service;

import br.com.floravel.floravel.modules.psicologo.repository.PsicologoRepository;
import br.com.floravel.floravel.modules.usuario.dto.AtualizarFotoResponseDTO;
import br.com.floravel.floravel.modules.usuario.dto.UsuarioMeResponseDTO;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PsicologoRepository psicologoRepository;

    @Transactional(readOnly = true)
    public UsuarioMeResponseDTO obterMeuPerfil(String usuarioId, String perfilIdToken) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RegraDeNegocioException("Usuário autenticado não encontrado."));

        return UsuarioMeResponseDTO.builder()
                .usuarioId(usuario.getId())
                .perfilId(perfilIdToken != null ? perfilIdToken : usuario.getId())
                .codigoPublico(usuario.getCodigoPublico())
                .nome(usuario.getNome())
                .email(usuario.getEmail())
                .fotoUrl(usuario.getFotoUrl())
                .tipoPerfil(usuario.getTipoPerfil() != null ? usuario.getTipoPerfil().name() : null)
                .empresaId(usuario.getEmpresaId())
                .build();
    }

    @Transactional
    public AtualizarFotoResponseDTO atualizarFoto(String usuarioId, String novaFotoUrl) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RegraDeNegocioException("Usuário autenticado não encontrado."));

        String urlLimpa = novaFotoUrl.trim();
        usuario.setFotoUrl(urlLimpa);
        usuarioRepository.save(usuario);

        if (usuario.getTipoPerfil() == TipoPerfil.PSICOLOGO) {
            psicologoRepository.findByUsuarioEmail(usuario.getEmail()).ifPresent(psi -> {
                psi.setFotoUrl(urlLimpa);
                psicologoRepository.save(psi);
            });
        }

        return AtualizarFotoResponseDTO.builder()
                .usuarioId(usuario.getId())
                .fotoUrl(urlLimpa)
                .mensagem("Foto de perfil atualizada com sucesso.")
                .build();
    }
}
