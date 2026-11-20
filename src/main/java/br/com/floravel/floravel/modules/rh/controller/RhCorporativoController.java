package br.com.floravel.floravel.modules.rh.controller;

import br.com.floravel.floravel.modules.rh.dto.*;
import br.com.floravel.floravel.modules.rh.service.RhCorporativoService;
import br.com.floravel.floravel.shared.security.JwtAuthInterceptor;
import br.com.floravel.floravel.shared.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rh")
@RequiredArgsConstructor
public class RhCorporativoController {

    private final RhCorporativoService rhService;

    private JwtService.JwtClaims extrairClaims(HttpServletRequest request) {
        return (JwtService.JwtClaims) request.getAttribute(JwtAuthInterceptor.ATTR_JWT_CLAIMS);
    }

    @GetMapping("/empresas/atual")
    public ResponseEntity<EmpresaResponseDTO> obterEmpresaAtual(HttpServletRequest request) {
        return ResponseEntity.ok(rhService.obterEmpresaAtual(extrairClaims(request)));
    }

    @PutMapping("/empresas/{empresaId}")
    public ResponseEntity<EmpresaResponseDTO> atualizarEmpresa(
            @PathVariable String empresaId,
            @Valid @RequestBody AtualizarEmpresaRequestDTO dto,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(rhService.atualizarEmpresa(empresaId, dto, extrairClaims(request)));
    }

    @GetMapping("/empresas/{empresaId}/licencas")
    public ResponseEntity<List<LicencaResponseDTO>> listarLicencas(
            @PathVariable String empresaId,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(rhService.listarLicencasPorEmpresa(empresaId, extrairClaims(request)));
    }

    @PostMapping("/licencas/convite")
    public ResponseEntity<LicencaResponseDTO> emitirConvite(
            @Valid @RequestBody ConviteLicencaRequestDTO dto,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rhService.emitirConviteLicenca(dto, extrairClaims(request)));
    }

    @PostMapping("/licencas/{licencaId}/reenviar")
    public ResponseEntity<LicencaResponseDTO> reenviarConvite(
            @PathVariable String licencaId,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(rhService.reenviarConviteLicenca(licencaId, extrairClaims(request)));
    }

    @PatchMapping("/licencas/{licencaId}/revogar")
    public ResponseEntity<LicencaResponseDTO> revogarLicenca(
            @PathVariable String licencaId,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(rhService.revogarLicenca(licencaId, extrairClaims(request)));
    }

    @PatchMapping("/licencas/{licencaId}/reativar")
    public ResponseEntity<LicencaResponseDTO> reativarLicenca(
            @PathVariable String licencaId,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(rhService.reativarLicenca(licencaId, extrairClaims(request)));
    }

    @PostMapping("/licencas/ativar")
    public ResponseEntity<LicencaResponseDTO> ativarLicenca(@Valid @RequestBody AtivacaoLicencaRequestDTO dto) {
        return ResponseEntity.ok(rhService.ativarLicencaComPortabilidade(dto));
    }

    @GetMapping("/empresas/{empresaId}/relatorio-k-anonimato")
    public ResponseEntity<RelatorioKAnonimatoResponseDTO> obterRelatorioKAnonimato(
            @PathVariable String empresaId,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(rhService.gerarRelatorioAgregadoKAnonimato(empresaId, extrairClaims(request)));
    }
}
