package br.com.floravel.floravel.modules.denuncia.service;

import br.com.floravel.floravel.modules.denuncia.model.Denuncia;
import br.com.floravel.floravel.modules.denuncia.repository.DenunciaRepository;

import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.modules.denuncia.dto.CriarDenunciaRequestDTO;
import br.com.floravel.floravel.modules.denuncia.dto.DenunciaResponseDTO;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DenunciaServiceTest {

    @Mock
    private DenunciaRepository denunciaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private DenunciaService denunciaService;

    private Usuario denunciante;
    private Usuario alvoMae;
    private Usuario alvoPsicologa;

    @BeforeEach
    void setUp() {
        denunciante = Usuario.builder()
                .id("user-mae-1")
                .nome("Mariana Silva")
                .tipoPerfil(TipoPerfil.MAE)
                .build();

        alvoMae = Usuario.builder()
                .id("user-mae-agressora")
                .nome("Participante Infratora")
                .tipoPerfil(TipoPerfil.MAE)
                .build();

        alvoPsicologa = Usuario.builder()
                .id("user-psi-1")
                .nome("Dra. Facilitadora")
                .tipoPerfil(TipoPerfil.PSICOLOGO)
                .build();
    }

    @Test
    @DisplayName("Deve acionar o Disjuntor de Sala (corte de mídia) quando >= 3 participantes denunciarem mãe em 2 minutos")
    void deveAcionarDisjuntorSalaParaMaeParticipante() {
        CriarDenunciaRequestDTO dto = CriarDenunciaRequestDTO.builder()
                .denuncianteUsuarioId("user-mae-1")
                .denunciadoUsuarioId("user-mae-agressora")
                .salaId("sala-ao-vivo-10")
                .motivo("xingamento_ligacao")
                .oQueFez("Ofendeu as participantes aos gritos durante o desabafo.")
                .oQueSentiu("Me senti intimidada e insegura na sala.")
                .bloquearUsuario(true)
                .build();

        when(usuarioRepository.findById("user-mae-1")).thenReturn(Optional.of(denunciante));
        when(usuarioRepository.findById("user-mae-agressora")).thenReturn(Optional.of(alvoMae));
        when(denunciaRepository.save(any(Denuncia.class))).thenAnswer(inv -> {
            Denuncia d = inv.getArgument(0);
            d.setId("den-123");
            return d;
        });

        when(denunciaRepository.contarDenunciasContraUsuarioDesde(eq("user-mae-agressora"), any(LocalDateTime.class)))
                .thenReturn(3L);
        when(denunciaRepository.contarDenunciantesDistintosNaSalaNoIntervalo(
                eq("sala-ao-vivo-10"), eq("user-mae-agressora"), any(LocalDateTime.class)))
                .thenReturn(3L);

        DenunciaResponseDTO response = denunciaService.registrarDenuncia(dto);

        assertTrue(response.getDisjuntorSalaAcionado());
        assertEquals("CORTE_IMEDIATO_MIDIA_E_ISOLAMENTO_NEUTRO", response.getAcaoDisjuntor());
        assertEquals("DISJUNTOR_MIDIA_CORTADA", response.getStatus());
        assertEquals(5, response.getPesoSeveridade());
    }

    @Test
    @DisplayName("Deve acionar alerta de plantão e pausa segura quando o alvo do disjuntor for psicóloga")
    void deveAcionarDisjuntorCriticoQuandoAlvoForPsicologa() {
        CriarDenunciaRequestDTO dto = CriarDenunciaRequestDTO.builder()
                .denuncianteUsuarioId("user-mae-1")
                .denunciadoUsuarioId("user-psi-1")
                .salaId("sala-ao-vivo-20")
                .motivo("conduta_antietica")
                .oQueFez("Conduta inadequada na condução da sala.")
                .oQueSentiu("Desamparo coletivo.")
                .bloquearUsuario(true)
                .build();

        when(usuarioRepository.findById("user-mae-1")).thenReturn(Optional.of(denunciante));
        when(usuarioRepository.findById("user-psi-1")).thenReturn(Optional.of(alvoPsicologa));
        when(denunciaRepository.save(any(Denuncia.class))).thenAnswer(inv -> {
            Denuncia d = inv.getArgument(0);
            d.setId("den-456");
            return d;
        });

        when(denunciaRepository.contarDenunciasContraUsuarioDesde(eq("user-psi-1"), any(LocalDateTime.class)))
                .thenReturn(3L);
        when(denunciaRepository.contarDenunciantesDistintosNaSalaNoIntervalo(
                eq("sala-ao-vivo-20"), eq("user-psi-1"), any(LocalDateTime.class)))
                .thenReturn(3L);

        DenunciaResponseDTO response = denunciaService.registrarDenuncia(dto);

        assertTrue(response.getDisjuntorSalaAcionado());
        assertEquals("ALERTA_PLANTAO_PAUSA_SEGURA_E_BLOQUEIO_AGENDA", response.getAcaoDisjuntor());
        assertEquals("DISJUNTOR_CRITICO_PSICOLOGO", response.getStatus());
    }

    @Test
    @DisplayName("Deve impedir que usuárias com bloqueio cruzado entrem na mesma roda (Matchmaking Seguro)")
    void deveImpedirMatchmakingQuandoHouverBloqueioCruzado() {
        when(denunciaRepository.existeBloqueioCruzadoEntreUsuarios("user-mae-1", "user-mae-2"))
                .thenReturn(false);
        when(denunciaRepository.existeBloqueioCruzadoEntreUsuarios("user-mae-1", "user-mae-agressora"))
                .thenReturn(true);

        RegraDeNegocioException ex = assertThrows(RegraDeNegocioException.class, () ->
                denunciaService.validarMatchmakingSeguro("user-mae-1", List.of("user-mae-2", "user-mae-agressora"))
        );

        assertTrue(ex.getMessage().contains("outro horário equivalente"));
    }
}
