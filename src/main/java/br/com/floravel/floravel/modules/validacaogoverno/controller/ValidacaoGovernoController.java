package br.com.floravel.floravel.modules.validacaogoverno.controller;

import br.com.floravel.floravel.modules.validacaogoverno.client.SimuladoGovernoIdentidadeClient;
import br.com.floravel.floravel.modules.validacaogoverno.service.ValidacaoGovernoService;

import br.com.floravel.floravel.modules.validacaogoverno.dto.GovernoValidacaoRequestDTO;
import br.com.floravel.floravel.modules.validacaogoverno.dto.GovernoValidacaoResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/governo")
@RequiredArgsConstructor
public class ValidacaoGovernoController {

    private final ValidacaoGovernoService validacaoGovernoService;

    @PostMapping("/validar-identidade")
    public ResponseEntity<GovernoValidacaoResponseDTO> validarIdentidade(
            @Valid @RequestBody GovernoValidacaoRequestDTO request
    ) {
        return ResponseEntity.ok(validacaoGovernoService.validarIdentidade(request));
    }

    @GetMapping("/status-integracao")
    public ResponseEntity<Map<String, Object>> statusIntegracao() {
        String provedor = validacaoGovernoService.getProvedorAtivo();
        return ResponseEntity.ok(Map.of(
                "provedorAtivo", provedor,
                "modoProducao", "SERPRO_DATAVALID_LIVE".equals(provedor),
                "regrasAtivas", Map.of(
                        "validacaoCpfModulo11", true,
                        "cruzamentoDataNascimentoReceita", true,
                        "protecaoMenorIdadeEcaArt17", true,
                        "filtroEspacoSeguroSexoFeminino", true
                ),
                "cpfsHomologacaoDemo", Map.of(
                        "adultaAprovada", SimuladoGovernoIdentidadeClient.CPF_DEMO_ADULTA,
                        "adolescente15AnosAntiFraude", SimuladoGovernoIdentidadeClient.CPF_DEMO_MENOR_15,
                        "masculinoEspacoSeguro", SimuladoGovernoIdentidadeClient.CPF_DEMO_MASCULINO,
                        "infanciaMenor13Anos", SimuladoGovernoIdentidadeClient.CPF_DEMO_INFANCIA_11
                )
        ));
    }
}
