package br.com.floravel.floravel.modules.pagamento.dto;

import br.com.floravel.floravel.modules.pagamento.model.TransacaoPagamento;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SplitPagamentoResponseDTO {

    private String id;
    private String idTransacaoGateway;
    private String maeId;
    private String psicologoId;
    private String tipoCobranca;
    private BigDecimal valorTotalPagoPelaMae;
    private BigDecimal valorSplitSubcontaPsicologa;
    private BigDecimal valorTaxaPlataformaFloravel;
    private BigDecimal baseTributavelNotaFiscalFloravel;
    private BigDecimal baseReciboProfissionalPsicologa;
    private String status;
    private boolean processamentoIdempotente;
    private String mensagemConformidadeFiscal;
    private LocalDateTime dataProcessamento;

    public static SplitPagamentoResponseDTO fromEntity(TransacaoPagamento entity, boolean idempotente) {
        return SplitPagamentoResponseDTO.builder()
                .id(entity.getId())
                .idTransacaoGateway(entity.getIdTransacaoGateway())
                .maeId(entity.getMaeId())
                .psicologoId(entity.getPsicologoId())
                .tipoCobranca(entity.getTipoCobranca())
                .valorTotalPagoPelaMae(entity.getValorTotal())
                .valorSplitSubcontaPsicologa(entity.getValorSplitPsicologo())
                .valorTaxaPlataformaFloravel(entity.getValorTaxaPlataforma())
                .baseTributavelNotaFiscalFloravel(entity.getValorTaxaPlataforma())
                .baseReciboProfissionalPsicologa(entity.getValorSplitPsicologo())
                .status(entity.getStatus())
                .processamentoIdempotente(idempotente)
                .mensagemConformidadeFiscal(
                        "Split Nativo Concluído (Sem Bitributação): NF da Florável emitida apenas sobre a taxa de tecnologia (R$ "
                                + entity.getValorTaxaPlataforma() + "); honorários profissionais (R$ "
                                + entity.getValorSplitPsicologo() + ") liquidados diretamente na subconta da psicóloga."
                )
                .dataProcessamento(entity.getDataProcessamento())
                .build();
    }
}
