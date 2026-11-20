package br.com.floravel.floravel.modules.pagamento.service;

import br.com.floravel.floravel.modules.pagamento.model.TransacaoPagamento;
import br.com.floravel.floravel.modules.pagamento.repository.TransacaoPagamentoRepository;

import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.modules.pagamento.dto.SolicitacaoEstornoRequestDTO;
import br.com.floravel.floravel.modules.pagamento.dto.SplitPagamentoResponseDTO;
import br.com.floravel.floravel.modules.pagamento.dto.WebhookPagamentoRequestDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PagamentoService {

    private static final BigDecimal TAXA_FIXA_SOCIAL = new BigDecimal("15.00");
    private static final BigDecimal TAXA_TETO_ETICO = new BigDecimal("20.00");
    private static final BigDecimal LIMIAR_CONSULTA_PADRAO = new BigDecimal("95.00");
    private static final long ANTECEDENCIA_MINIMA_MINUTOS_ESTORNO = 120; // > 2 horas (120 min)

    private final TransacaoPagamentoRepository transacaoRepository;

    @Transactional
    public SplitPagamentoResponseDTO processarWebhookComSplit(WebhookPagamentoRequestDTO dto, String webhookSignature) {
        if (webhookSignature == null || webhookSignature.isBlank()) {
            throw new RegraDeNegocioException("Assinatura criptográfica do webhook (X-Webhook-Signature) ausente ou inválida.");
        }

        String idGateway = dto.getIdTransacaoGateway().trim();

        // 1. Idempotência Rigorosa: se o gateway reenviar a mesma transação, retorna 200 sem duplicar
        Optional<TransacaoPagamento> existenteOpt = transacaoRepository.findByIdTransacaoGateway(idGateway);
        if (existenteOpt.isPresent()) {
            return SplitPagamentoResponseDTO.fromEntity(existenteOpt.get(), true);
        }

        // 2. Cálculo do Split Ético (CFP & Blindagem contra Bitributação)
        BigDecimal valorTotal = dto.getValorTotal().setScale(2, RoundingMode.HALF_UP);
        BigDecimal valorTaxaPlataforma = calcularTakeRateEtico(valorTotal);
        BigDecimal valorSplitPsicologa = valorTotal.subtract(valorTaxaPlataforma).setScale(2, RoundingMode.HALF_UP);

        TransacaoPagamento novaTransacao = TransacaoPagamento.builder()
                .idTransacaoGateway(idGateway)
                .maeId(dto.getMaeId().trim())
                .psicologoId(dto.getPsicologoId() != null ? dto.getPsicologoId().trim() : null)
                .agendamentoId(dto.getAgendamentoId() != null ? dto.getAgendamentoId().trim() : null)
                .tipoCobranca(dto.getTipoCobranca().trim().toUpperCase())
                .valorTotal(valorTotal)
                .valorSplitPsicologo(valorSplitPsicologa)
                .valorTaxaPlataforma(valorTaxaPlataforma)
                .status("CONFIRMADO")
                .dataHoraSessao(dto.getDataHoraSessao())
                .build();

        TransacaoPagamento salva = transacaoRepository.save(novaTransacao);
        return SplitPagamentoResponseDTO.fromEntity(salva, false);
    }

    @Transactional
    public SplitPagamentoResponseDTO solicitarEstorno(SolicitacaoEstornoRequestDTO dto) {
        String idGateway = dto.getIdTransacaoGateway().trim();
        TransacaoPagamento transacao = transacaoRepository.findByIdTransacaoGateway(idGateway)
                .orElseThrow(() -> new RegraDeNegocioException("Transação não localizada para o ID: " + idGateway));

        if ("ESTORNADO".equalsIgnoreCase(transacao.getStatus())) {
            return SplitPagamentoResponseDTO.fromEntity(transacao, true);
        }

        LocalDateTime agora = dto.getMomentoSolicitacao() != null ? dto.getMomentoSolicitacao() : LocalDateTime.now();

        if (transacao.getDataHoraSessao() != null) {
            long minutosAteSessao = Duration.between(agora, transacao.getDataHoraSessao()).toMinutes();
            if (minutosAteSessao <= ANTECEDENCIA_MINIMA_MINUTOS_ESTORNO) {
                throw new RegraDeNegocioException(
                        "Cancelamento tardio (menos de 2 horas para a sessão): o estorno automático não é permitido para proteger a reserva de agenda da psicóloga."
                );
            }
        }

        transacao.setStatus("ESTORNADO");
        TransacaoPagamento atualizada = transacaoRepository.save(transacao);
        return SplitPagamentoResponseDTO.fromEntity(atualizada, false);
    }

    public BigDecimal calcularTakeRateEtico(BigDecimal valorTotal) {
        if (valorTotal.compareTo(LIMIAR_CONSULTA_PADRAO) >= 0) {
            return TAXA_TETO_ETICO;
        }
        return TAXA_FIXA_SOCIAL;
    }
}
