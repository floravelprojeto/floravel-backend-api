package br.com.floravel.floravel.domain.auth;

import br.com.floravel.floravel.domain.auth.dto.ConfirmarEmailRequestDTO;
import br.com.floravel.floravel.domain.auth.dto.ConfirmarEmailResponseDTO;
import br.com.floravel.floravel.domain.auth.dto.LoginRequestDTO;
import br.com.floravel.floravel.domain.auth.dto.LoginResponseDTO;
import br.com.floravel.floravel.domain.auth.dto.OAuthGoogleRequestDTO;
import br.com.floravel.floravel.domain.auth.dto.ReenviarCodigoRequestDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final GoogleOAuthClient googleOAuthClient;

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO dto) {
        return ResponseEntity.ok(authService.autenticar(dto));
    }

    @PostMapping("/oauth/google")
    public ResponseEntity<LoginResponseDTO> loginGoogle(@Valid @RequestBody OAuthGoogleRequestDTO dto) {
        return ResponseEntity.ok(authService.autenticarComGoogle(dto));
    }

    @GetMapping("/oauth/google/config")
    public ResponseEntity<Map<String, Object>> googleConfig() {
        return ResponseEntity.ok(Map.of(
                "enabled", googleOAuthClient.isConfigured(),
                "clientId", googleOAuthClient.getConfiguredClientId()
        ));
    }

    @PostMapping("/confirmar-email")
    public ResponseEntity<ConfirmarEmailResponseDTO> confirmarEmail(
            @Valid @RequestBody ConfirmarEmailRequestDTO dto) {
        ConfirmarEmailResponseDTO resposta = authService.confirmarEmail(dto);
        return ResponseEntity.ok(resposta);
    }

    @PostMapping("/reenviar-codigo")
    public ResponseEntity<ConfirmarEmailResponseDTO> reenviarCodigo(
            @Valid @RequestBody ReenviarCodigoRequestDTO dto) {
        ConfirmarEmailResponseDTO resposta = authService.reenviarCodigo(dto);
        return ResponseEntity.ok(resposta);
    }
}
