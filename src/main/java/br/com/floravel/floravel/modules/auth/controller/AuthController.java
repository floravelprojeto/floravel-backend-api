package br.com.floravel.floravel.modules.auth.controller;

import br.com.floravel.floravel.modules.auth.client.GoogleOAuthClient;
import br.com.floravel.floravel.modules.auth.dto.ConfirmarEmailRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.ConfirmarEmailResponseDTO;
import br.com.floravel.floravel.modules.auth.dto.EsqueciSenhaRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.EsqueciSenhaResponseDTO;
import br.com.floravel.floravel.modules.auth.dto.LoginRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.LoginResponseDTO;
import br.com.floravel.floravel.modules.auth.dto.OAuthGoogleRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.RedefinirSenhaRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.RedefinirSenhaResponseDTO;
import br.com.floravel.floravel.modules.auth.dto.ReenviarCodigoRequestDTO;
import br.com.floravel.floravel.modules.auth.service.AuthService;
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

    @PostMapping("/esqueci-senha")
    public ResponseEntity<EsqueciSenhaResponseDTO> esqueciSenha(
            @Valid @RequestBody EsqueciSenhaRequestDTO dto) {
        return ResponseEntity.ok(authService.solicitarRecuperacaoSenha(dto));
    }

    @PostMapping("/redefinir-senha")
    public ResponseEntity<RedefinirSenhaResponseDTO> redefinirSenha(
            @Valid @RequestBody RedefinirSenhaRequestDTO dto) {
        return ResponseEntity.ok(authService.redefinirSenha(dto));
    }
}
