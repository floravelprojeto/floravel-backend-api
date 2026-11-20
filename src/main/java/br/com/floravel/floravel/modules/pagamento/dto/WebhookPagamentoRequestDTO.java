package br.com.floravel.floravel.modules.pagamento.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebhookPagamentoRequestDTO {

    @NotBlank(message = "O ID da transação do gateway é obrigatório para garantir idempotência.")
    private String idTransacaoGateway;

    @NotBlank(message = "O ID da mãe pagadora é obrigatório.")
    private String maeId;

    private String psicologoId;

    private String agendamentoId;

    @NotBlank(message = "O tipo de cobrança deve ser informado (CONSULTA_AVULSA ou PLANO_PLUS_MENSAL).")
    private String tipoCobranca;

    @NotNull(message = "O valor total da transação é obrigatório.")
    @DecimalMin(value = "20.00", message = "O valor mínimo de transação é R$ 20,00.")
    private BigDecimal valorTotal;

    private LocalDateTime dataHoraSessao;
}
