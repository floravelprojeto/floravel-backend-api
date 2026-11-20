package br.com.floravel.floravel.modules.auth.service;

import br.com.floravel.floravel.modules.auth.client.GoogleOAuthClient;
import br.com.floravel.floravel.modules.auth.dto.ConfirmarEmailRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.EsqueciSenhaRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.EsqueciSenhaResponseDTO;
import br.com.floravel.floravel.modules.auth.dto.RedefinirSenhaRequestDTO;
import br.com.floravel.floravel.modules.auth.exception.CodigoExpiradoException;
import br.com.floravel.floravel.modules.auth.exception.CodigoInvalidoException;
import br.com.floravel.floravel.modules.auth.model.TokenConfirmacaoEmail;
import br.com.floravel.floravel.modules.auth.model.TokenRecuperacaoSenha;
import br.com.floravel.floravel.modules.auth.repository.TokenConfirmacaoEmailRepository;
import br.com.floravel.floravel.modules.auth.repository.TokenRecuperacaoSenhaRepository;
import br.com.floravel.floravel.modules.mae.repository.MaeRepository;
import br.com.floravel.floravel.modules.psicologo.repository.PsicologoRepository;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private TokenConfirmacaoEmailRepository tokenRepository;
    @Mock
    private TokenRecuperacaoSenhaRepository tokenRecuperacaoSenhaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private MaeRepository maeRepository;
    @Mock
    private PsicologoRepository psicologoRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private EmailService emailService;
    @Mock
    private GoogleOAuthClient googleOAuthClient;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("Deve gerar código de 6 dígitos, armazenar hash BCrypt com TTL de 15 minutos e invalidar tokens anteriores")
    void deveGerarCodigoEArmazenarHashComTtlDe15Minutos() {
        BCryptPasswordEncoder realEncoder = new BCryptPasswordEncoder();
        Usuario usuario = Usuario.builder()
                .id("usr-1")
                .nome("Ana Paula")
                .email("ana@floravel.com")
                .tipoPerfil(TipoPerfil.MAE)
                .build();

        when(usuarioRepository.findByEmail("ana@floravel.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.encode(anyString())).thenAnswer(inv -> realEncoder.encode(inv.getArgument(0)));
        when(tokenRecuperacaoSenhaRepository.save(any(TokenRecuperacaoSenha.class))).thenAnswer(inv -> inv.getArgument(0));

        LocalDateTime antes = LocalDateTime.now();
        EsqueciSenhaResponseDTO response = authService.solicitarRecuperacaoSenha(
                EsqueciSenhaRequestDTO.builder().email("  ANA@floravel.com ").build()
        );
        LocalDateTime depois = LocalDateTime.now();

        assertEquals("ana@floravel.com", response.getEmail());
        assertEquals(15, response.getExpiracaoMinutos());

        ArgumentCaptor<TokenRecuperacaoSenha> tokenCaptor = ArgumentCaptor.forClass(TokenRecuperacaoSenha.class);
        ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);

        InOrder inOrder = inOrder(tokenRecuperacaoSenhaRepository, emailService);
        inOrder.verify(tokenRecuperacaoSenhaRepository).invalidarTokensAnteriores(usuario);
        inOrder.verify(tokenRecuperacaoSenhaRepository).save(tokenCaptor.capture());
        inOrder.verify(emailService).enviarCodigoRecuperacaoSenha(eq("ana@floravel.com"), eq("Ana Paula"), codigoCaptor.capture());

        TokenRecuperacaoSenha salvo = tokenCaptor.getValue();
        String codigoEnviado = codigoCaptor.getValue();
        assertTrue(codigoEnviado.matches("^\\d{6}$"));
        assertNotEquals(codigoEnviado, salvo.getCodigoHash());
        assertTrue(realEncoder.matches(codigoEnviado, salvo.getCodigoHash()));
        assertFalse(salvo.getUsado());

        long minutosAteExpirar = Duration.between(antes, salvo.getDataExpiracao()).toMinutes();
        assertTrue(minutosAteExpirar >= 14 && minutosAteExpirar <= 15);
        assertTrue(salvo.getDataExpiracao().isBefore(depois.plusMinutes(16)));
    }

    @Test
    @DisplayName("Deve validar hash antes da expiração e falhar se consumo atômico retornar 0")
    void deveValidarHashAntesDaExpiracaoEFalharQuandoConsumoAtomicoForZero() {
        Usuario usuario = Usuario.builder().id("usr-2").email("bia@floravel.com").build();
        TokenRecuperacaoSenha expirado = TokenRecuperacaoSenha.builder()
                .id("tok-1")
                .usuario(usuario)
                .codigoHash("hash-bcrypt")
                .dataExpiracao(LocalDateTime.now().minusMinutes(5))
                .usado(false)
                .build();

        when(tokenRecuperacaoSenhaRepository
                .findFirstByUsuarioEmailAndUsadoFalseOrderByDataCriacaoDescIdDesc("bia@floravel.com"))
                .thenReturn(Optional.of(expirado));

        // Código incorreto em token expirado deve lançar CodigoInvalidoException
        when(passwordEncoder.matches("000000", "hash-bcrypt")).thenReturn(false);
        assertThrows(CodigoInvalidoException.class, () -> authService.redefinirSenha(
                RedefinirSenhaRequestDTO.builder()
                        .email("bia@floravel.com")
                        .codigo("000000")
                        .novaSenha("nova1234")
                        .build()
        ));

        // Código correto em token expirado deve lançar CodigoExpiradoException
        when(passwordEncoder.matches("123456", "hash-bcrypt")).thenReturn(true);
        assertThrows(CodigoExpiradoException.class, () -> authService.redefinirSenha(
                RedefinirSenhaRequestDTO.builder()
                        .email("bia@floravel.com")
                        .codigo("123456")
                        .novaSenha("nova1234")
                        .build()
        ));

        // Token válido porém consumido concorrentemente (consumirTokenAtomicamente == 0)
        expirado.setDataExpiracao(LocalDateTime.now().plusMinutes(10));
        when(tokenRecuperacaoSenhaRepository.consumirTokenAtomicamente("tok-1")).thenReturn(0);
        assertThrows(CodigoInvalidoException.class, () -> authService.redefinirSenha(
                RedefinirSenhaRequestDTO.builder()
                        .email("bia@floravel.com")
                        .codigo("123456")
                        .novaSenha("nova1234")
                        .build()
        ));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve disparar e-mail de boas-vindas apenas na primeira confirmação de e-mail")
    void deveDispararBoasVindasApenasNaPrimeiraConfirmacao() {
        Usuario naoVerificado = Usuario.builder()
                .id("usr-3")
                .nome("Clara Luz")
                .email("clara@floravel.com")
                .emailVerificado(false)
                .build();

        TokenConfirmacaoEmail token = TokenConfirmacaoEmail.builder()
                .id("conf-1")
                .usuario(naoVerificado)
                .codigo("123456")
                .dataExpiracao(LocalDateTime.now().plusMinutes(10))
                .usado(false)
                .build();

        when(usuarioRepository.findByEmail("clara@floravel.com")).thenReturn(Optional.of(naoVerificado));
        when(tokenRepository.findFirstByUsuarioEmailAndCodigoAndUsadoFalseOrderByDataCriacaoDesc("clara@floravel.com", "123456"))
                .thenReturn(Optional.of(token));

        authService.confirmarEmail(ConfirmarEmailRequestDTO.builder()
                .email("clara@floravel.com")
                .codigo("123456")
                .build());

        verify(emailService, times(1)).enviarEmailBoasVindas("clara@floravel.com", "Clara Luz");

        // Segunda chamada com emailVerificado == true não deve chamar enviarEmailBoasVindas novamente
        authService.confirmarEmail(ConfirmarEmailRequestDTO.builder()
                .email("clara@floravel.com")
                .codigo("123456")
                .build());

        verifyNoMoreInteractions(emailService);
    }
}
