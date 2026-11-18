package br.com.floravel.floravel.domain.rh;

import br.com.floravel.floravel.domain.rh.dto.AtivacaoLicencaRequestDTO;
import br.com.floravel.floravel.domain.rh.dto.ConviteLicencaRequestDTO;
import br.com.floravel.floravel.domain.rh.dto.LicencaResponseDTO;
import br.com.floravel.floravel.domain.rh.dto.RelatorioKAnonimatoResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rh")
@RequiredArgsConstructor
public class RhCorporativoController {

    private final RhCorporativoService rhService;

    @PostMapping("/licencas/convite")
    public ResponseEntity<LicencaResponseDTO> emitirConvite(@Valid @RequestBody ConviteLicencaRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rhService.emitirConviteLicenca(dto));
    }

    @PostMapping("/licencas/ativar")
    public ResponseEntity<LicencaResponseDTO> ativarLicenca(@Valid @RequestBody AtivacaoLicencaRequestDTO dto) {
        return ResponseEntity.ok(rhService.ativarLicencaComPortabilidade(dto));
    }

    @GetMapping("/empresas/{empresaId}/relatorio-k-anonimato")
    public ResponseEntity<RelatorioKAnonimatoResponseDTO> obterRelatorioKAnonimato(@PathVariable String empresaId) {
        return ResponseEntity.ok(rhService.gerarRelatorioAgregadoKAnonimato(empresaId));
    }
}
