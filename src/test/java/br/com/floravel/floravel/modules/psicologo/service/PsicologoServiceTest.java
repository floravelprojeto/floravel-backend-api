package br.com.floravel.floravel.modules.psicologo.service;

import br.com.floravel.floravel.modules.psicologo.model.Psicologo;
import br.com.floravel.floravel.modules.psicologo.repository.PsicologoRepository;

import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.modules.psicologo.dto.CadastroPsicologoRequestDTO;
import br.com.floravel.floravel.modules.psicologo.dto.PsicologoResponseDTO;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PsicologoServiceTest {

    @Mock
    private PsicologoRepository psicologoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private PsicologoService psicologoService;

    @Test
    @DisplayName("Deve credenciar psicóloga com CRP único e retornar diretriz Zero Prontuário CFP")
    void deveCredenciarPsicologaComSucesso() {
        CadastroPsicologoRequestDTO dto = CadastroPsicologoRequestDTO.builder()
                .nome("Dra. Helena Souza")
                .email("helena@floravel.com.br")
                .senha("segredo123")
                .crp("06/142980")
                .biografia("Psicóloga Perinatal")
                .valorConsulta(new BigDecimal("100.00"))
                .build();

        when(usuarioRepository.existsByEmail("helena@floravel.com.br")).thenReturn(false);
        when(psicologoRepository.existsByCrp("06/142980")).thenReturn(false);
        when(passwordEncoder.encode("segredo123")).thenReturn("hash_bcrypt");
        when(psicologoRepository.save(any(Psicologo.class))).thenAnswer(inv -> {
            Psicologo p = inv.getArgument(0);
            p.setId("psi-uuid-1");
            return p;
        });

        PsicologoResponseDTO res = psicologoService.cadastrarPsicologo(dto);

        assertEquals("psi-uuid-1", res.getId());
        assertEquals("Dra. Helena Souza", res.getNome());
        assertEquals("06/142980", res.getCrp());
        assertTrue(res.getDiretrizZeroProntuario().contains("não armazena prontuários"));
    }

    @Test
    @DisplayName("Deve impedir credenciamento de psicóloga com registro CRP já cadastrado")
    void deveImpedirCrpDuplicado() {
        CadastroPsicologoRequestDTO dto = CadastroPsicologoRequestDTO.builder()
                .nome("Outra Psicóloga")
                .email("outra@floravel.com.br")
                .senha("segredo123")
                .crp("06/142980")
                .build();

        when(usuarioRepository.existsByEmail("outra@floravel.com.br")).thenReturn(false);
        when(psicologoRepository.existsByCrp("06/142980")).thenReturn(true);

        assertThrows(RegraDeNegocioException.class, () -> psicologoService.cadastrarPsicologo(dto));
    }
}
