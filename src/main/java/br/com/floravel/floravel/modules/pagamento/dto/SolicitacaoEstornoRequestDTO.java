package br.com.floravel.floravel.modules.pagamento.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SolicitacaoEstornoRequestDTO {

    @NotBlank(message = "O ID da transação no gateway é obrigatório.")
    private String idTransacaoGateway;

    private LocalDateTime momentoSolicitacao;
}
