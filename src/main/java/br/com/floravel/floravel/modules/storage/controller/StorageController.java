package br.com.floravel.floravel.modules.storage.controller;

import br.com.floravel.floravel.modules.storage.dto.PresignedUrlRequestDTO;
import br.com.floravel.floravel.modules.storage.dto.PresignedUrlResponseDTO;
import br.com.floravel.floravel.modules.storage.service.StorageService;
import br.com.floravel.floravel.shared.security.JwtAuthInterceptor;
import br.com.floravel.floravel.shared.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/storage")
@RequiredArgsConstructor
public class StorageController {

    private final StorageService storageService;

    @PostMapping("/presigned-url")
    public ResponseEntity<PresignedUrlResponseDTO> gerarPresignedUrl(
            @Valid @RequestBody PresignedUrlRequestDTO request,
            HttpServletRequest httpRequest) {
        JwtService.JwtClaims claims = (JwtService.JwtClaims) httpRequest.getAttribute(JwtAuthInterceptor.ATTR_JWT_CLAIMS);
        String usuarioId = claims != null ? claims.getUsuarioId() : null;
        return ResponseEntity.ok(storageService.gerarPresignedUploadFoto(usuarioId, request));
    }
}
