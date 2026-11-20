package br.com.floravel.floravel.modules.pagamento.controller;

import br.com.floravel.floravel.modules.pagamento.service.PagamentoService;

import br.com.floravel.floravel.modules.pagamento.dto.SolicitacaoEstornoRequestDTO;
import br.com.floravel.floravel.modules.pagamento.dto.SplitPagamentoResponseDTO;
import br.com.floravel.floravel.modules.pagamento.dto.WebhookPagamentoRequestDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pagamentos")
@RequiredArgsConstructor
public class PagamentoController {

    private final PagamentoService pagamentoService;

    @PostMapping("/webhook")
    public ResponseEntity<SplitPagamentoResponseDTO> receberWebhook(
            @RequestHeader(value = "X-Webhook-Signature", required = false) String signature,
            @Valid @RequestBody WebhookPagamentoRequestDTO dto) {
        return ResponseEntity.ok(pagamentoService.processarWebhookComSplit(dto, signature));
    }

    @PostMapping("/estorno")
    public ResponseEntity<SplitPagamentoResponseDTO> solicitarEstorno(
            @Valid @RequestBody SolicitacaoEstornoRequestDTO dto) {
        return ResponseEntity.ok(pagamentoService.solicitarEstorno(dto));
    }
}
