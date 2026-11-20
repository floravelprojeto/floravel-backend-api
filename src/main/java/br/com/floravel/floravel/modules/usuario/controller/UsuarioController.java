package br.com.floravel.floravel.modules.usuario.controller;

import br.com.floravel.floravel.modules.storage.dto.PresignedUrlRequestDTO;
import br.com.floravel.floravel.modules.storage.dto.PresignedUrlResponseDTO;
import br.com.floravel.floravel.modules.storage.service.StorageService;
import br.com.floravel.floravel.modules.usuario.dto.AtualizarFotoRequestDTO;
import br.com.floravel.floravel.modules.usuario.dto.AtualizarFotoResponseDTO;
import br.com.floravel.floravel.modules.usuario.dto.UsuarioMeResponseDTO;
import br.com.floravel.floravel.modules.usuario.service.UsuarioService;
import br.com.floravel.floravel.shared.security.JwtAuthInterceptor;
import br.com.floravel.floravel.shared.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final StorageService storageService;

    @GetMapping("/me")
    public ResponseEntity<UsuarioMeResponseDTO> obterMeuPerfil(HttpServletRequest httpRequest) {
        JwtService.JwtClaims claims = (JwtService.JwtClaims) httpRequest.getAttribute(JwtAuthInterceptor.ATTR_JWT_CLAIMS);
        if (claims == null || claims.getUsuarioId() == null) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(usuarioService.obterMeuPerfil(claims.getUsuarioId(), claims.getPerfilId()));
    }

    @PostMapping("/me/foto/presigned-url")
    public ResponseEntity<PresignedUrlResponseDTO> gerarPresignedUrlFoto(
            @Valid @RequestBody PresignedUrlRequestDTO request,
            HttpServletRequest httpRequest) {
        JwtService.JwtClaims claims = (JwtService.JwtClaims) httpRequest.getAttribute(JwtAuthInterceptor.ATTR_JWT_CLAIMS);
        if (claims == null || claims.getUsuarioId() == null) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(storageService.gerarPresignedUploadFoto(claims.getUsuarioId(), request));
    }

    @PatchMapping("/me/foto")
    public ResponseEntity<AtualizarFotoResponseDTO> atualizarFoto(
            @Valid @RequestBody AtualizarFotoRequestDTO request,
            HttpServletRequest httpRequest) {
        JwtService.JwtClaims claims = (JwtService.JwtClaims) httpRequest.getAttribute(JwtAuthInterceptor.ATTR_JWT_CLAIMS);
        if (claims == null || claims.getUsuarioId() == null) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(usuarioService.atualizarFoto(claims.getUsuarioId(), request.getFotoUrl()));
    }
}
