package br.com.floravel.floravel.modules.pagamento.service;

import br.com.floravel.floravel.modules.pagamento.model.TransacaoPagamento;
import br.com.floravel.floravel.modules.pagamento.repository.TransacaoPagamentoRepository;

import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.modules.pagamento.dto.SolicitacaoEstornoRequestDTO;
import br.com.floravel.floravel.modules.pagamento.dto.SplitPagamentoResponseDTO;
import br.com.floravel.floravel.modules.pagamento.dto.WebhookPagamentoRequestDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PagamentoServiceTest {

    @Mock
    private TransacaoPagamentoRepository transacaoRepository;

    @InjectMocks
    private PagamentoService pagamentoService;

    @Test
    @DisplayName("Deve calcular split ético de R$ 100,00 (R$ 80 psicóloga / R$ 20 Florável) sem bitributação")
    void deveCalcularSplitEticoSemBitributacao() {
        WebhookPagamentoRequestDTO dto = WebhookPagamentoRequestDTO.builder()
                .idTransacaoGateway("pay_asaas_001")
                .maeId("mae-1")
                .psicologoId("psi-1")
                .tipoCobranca("CONSULTA_AVULSA")
                .valorTotal(new BigDecimal("100.00"))
                .dataHoraSessao(LocalDateTime.now().plusHours(24))
                .build();

        when(transacaoRepository.findByIdTransacaoGateway("pay_asaas_001")).thenReturn(Optional.empty());
        when(transacaoRepository.save(any(TransacaoPagamento.class))).thenAnswer(inv -> {
            TransacaoPagamento t = inv.getArgument(0);
            t.setId("uuid-trans-1");
            return t;
        });

        SplitPagamentoResponseDTO res = pagamentoService.processarWebhookComSplit(dto, "sha256=assinatura_valida");

        assertFalse(res.isProcessamentoIdempotente());
        assertEquals(new BigDecimal("100.00"), res.getValorTotalPagoPelaMae());
        assertEquals(new BigDecimal("80.00"), res.getValorSplitSubcontaPsicologa());
        assertEquals(new BigDecimal("20.00"), res.getValorTaxaPlataformaFloravel());
        assertEquals(new BigDecimal("20.00"), res.getBaseTributavelNotaFiscalFloravel());
        assertEquals(new BigDecimal("80.00"), res.getBaseReciboProfissionalPsicologa());
        verify(transacaoRepository, times(1)).save(any(TransacaoPagamento.class));
    }

    @Test
    @DisplayName("Deve garantir idempotência rigorosa quando o gateway reenviar o mesmo webhook")
    void deveGarantirIdempotenciaQuandoWebhookForReenviado() {
        TransacaoPagamento jaExistente = TransacaoPagamento.builder()
                .id("uuid-trans-1")
                .idTransacaoGateway("pay_asaas_001")
                .maeId("mae-1")
                .psicologoId("psi-1")
                .tipoCobranca("CONSULTA_AVULSA")
                .valorTotal(new BigDecimal("100.00"))
                .valorSplitPsicologo(new BigDecimal("80.00"))
                .valorTaxaPlataforma(new BigDecimal("20.00"))
                .status("CONFIRMADO")
                .build();

        when(transacaoRepository.findByIdTransacaoGateway("pay_asaas_001")).thenReturn(Optional.of(jaExistente));

        WebhookPagamentoRequestDTO dto = WebhookPagamentoRequestDTO.builder()
                .idTransacaoGateway("pay_asaas_001")
                .maeId("mae-1")
                .tipoCobranca("CONSULTA_AVULSA")
                .valorTotal(new BigDecimal("100.00"))
                .build();

        SplitPagamentoResponseDTO res = pagamentoService.processarWebhookComSplit(dto, "sha256=assinatura_valida");

        assertTrue(res.isProcessamentoIdempotente());
        assertEquals("uuid-trans-1", res.getId());
        verify(transacaoRepository, never()).save(any(TransacaoPagamento.class));
    }

    @Test
    @DisplayName("Deve impedir estorno automático quando faltarem menos de 2 horas para a sessão")
    void deveBloquearEstornoComMenosDeDuasHorasDeAntecedencia() {
        LocalDateTime agora = LocalDateTime.now();
        TransacaoPagamento transacao = TransacaoPagamento.builder()
                .id("uuid-trans-2")
                .idTransacaoGateway("pay_asaas_002")
                .maeId("mae-1")
                .psicologoId("psi-1")
                .tipoCobranca("CONSULTA_AVULSA")
                .valorTotal(new BigDecimal("100.00"))
                .valorSplitPsicologo(new BigDecimal("80.00"))
                .valorTaxaPlataforma(new BigDecimal("20.00"))
                .status("CONFIRMADO")
                .dataHoraSessao(agora.plusMinutes(45)) // Faltam apenas 45 minutos (< 2 horas)
                .build();

        when(transacaoRepository.findByIdTransacaoGateway("pay_asaas_002")).thenReturn(Optional.of(transacao));

        SolicitacaoEstornoRequestDTO estornoDto = SolicitacaoEstornoRequestDTO.builder()
                .idTransacaoGateway("pay_asaas_002")
                .momentoSolicitacao(agora)
                .build();

        assertThrows(RegraDeNegocioException.class, () -> pagamentoService.solicitarEstorno(estornoDto));
        verify(transacaoRepository, never()).save(any(TransacaoPagamento.class));
    }
}
