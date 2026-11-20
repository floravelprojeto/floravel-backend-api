package br.com.floravel.floravel.modules.pagamento.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "transacoes_pagamento",
    indexes = {
        @Index(name = "idx_transacoes_mae_status", columnList = "mae_id, status")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransacaoPagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "id_transacao_gateway", nullable = false, unique = true, length = 100)
    private String idTransacaoGateway;

    @Column(name = "mae_id", nullable = false, length = 36)
    private String maeId;

    @Column(name = "psicologo_id", length = 36)
    private String psicologoId;

    @Column(name = "agendamento_id", length = 36)
    private String agendamentoId;

    @Column(name = "tipo_cobranca", nullable = false, length = 50)
    private String tipoCobranca;

    @Column(name = "valor_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorTotal;

    @Column(name = "valor_split_psicologo", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorSplitPsicologo;

    @Column(name = "valor_taxa_plataforma", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorTaxaPlataforma;

    @Builder.Default
    @Column(nullable = false, length = 50)
    private String status = "CONFIRMADO";

    @Column(name = "data_hora_sessao")
    private LocalDateTime dataHoraSessao;

    @CreationTimestamp
    @Column(name = "data_processamento", updatable = false)
    private LocalDateTime dataProcessamento;
}
