package br.com.floravel.floravel.modules.feedback.service;

import br.com.floravel.floravel.modules.feedback.model.FeedbackReuniao;
import br.com.floravel.floravel.modules.feedback.repository.FeedbackPlataformaRepository;
import br.com.floravel.floravel.modules.feedback.repository.FeedbackReuniaoRepository;

import br.com.floravel.floravel.modules.feedback.dto.FeedbackReuniaoRequestDTO;
import br.com.floravel.floravel.modules.feedback.dto.MuralFeedbackItemDTO;
import br.com.floravel.floravel.modules.reuniao.model.SalaReuniao;
import br.com.floravel.floravel.modules.reuniao.repository.SalaReuniaoRepository;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock
    private FeedbackReuniaoRepository feedbackReuniaoRepository;

    @Mock
    private FeedbackPlataformaRepository feedbackPlataformaRepository;

    @Mock
    private SalaReuniaoRepository salaReuniaoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private FeedbackService feedbackService;

    @Test
    @DisplayName("Deve permitir registrar avaliação de reunião apenas com estrelas e texto opcional (nulo)")
    void deveRegistrarFeedbackComTextoOpcionalNulo() {
        SalaReuniao sala = SalaReuniao.builder().id("sala-1").titulo("Roda Pós-Parto").build();
        Usuario usuario = Usuario.builder().id("user-1").nome("Mariana Silva").build();

        when(salaReuniaoRepository.findById("sala-1")).thenReturn(Optional.of(sala));
        when(usuarioRepository.findById("user-1")).thenReturn(Optional.of(usuario));
        when(feedbackReuniaoRepository.save(any(FeedbackReuniao.class))).thenAnswer(inv -> {
            FeedbackReuniao f = inv.getArgument(0);
            f.setId("fb-123");
            return f;
        });

        FeedbackReuniaoRequestDTO dto = FeedbackReuniaoRequestDTO.builder()
                .salaId("sala-1")
                .usuarioId("user-1")
                .notaSatisfacao(5)
                .atendeuExpectativa("sim")
                .oQueAchouTexto(null) // Opcional!
                .build();

        String idGerado = feedbackService.registrarFeedbackReuniao(dto);
        assertEquals("fb-123", idGerado);
    }

    @Test
    @DisplayName("Deve anonimizar automaticamente o sobrenome da mãe nos relatos públicos (LGPD: 'Mariana Silva' -> 'Mariana S.')")
    void deveAnonimizarSobrenomeDaMaeNosRelatosPublicos() {
        Usuario usuario = Usuario.builder().id("user-1").nome("Mariana Silva").build();
        SalaReuniao sala = SalaReuniao.builder().id("sala-1").titulo("Sobrecarga Materna").build();

        FeedbackReuniao fb = FeedbackReuniao.builder()
                .id("fb-1")
                .usuario(usuario)
                .sala(sala)
                .notaSatisfacao(5)
                .oQueAchouTexto("Acolhimento maravilhoso!")
                .permitirDivulgacaoAnonima(true)
                .build();

        when(feedbackPlataformaRepository.findAllByOrderByDataEnvioDesc()).thenReturn(List.of());
        when(feedbackReuniaoRepository.findPublicosParaMural()).thenReturn(List.of(fb));

        List<MuralFeedbackItemDTO> itens = feedbackService.listarMuralFeedbacks("Todos");

        assertEquals(1, itens.size());
        assertEquals("Mariana S.", itens.get(0).getAutor());
        assertEquals(5, itens.get(0).getNota());
    }
}
