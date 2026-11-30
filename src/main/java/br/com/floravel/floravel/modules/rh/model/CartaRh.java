package br.com.floravel.floravel.modules.rh.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "cartas_rh",
    indexes = {
        @Index(name = "idx_cartas_rh_empresa", columnList = "empresa_id, data_envio"),
        @Index(name = "idx_cartas_rh_mae", columnList = "mae_id, data_envio")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartaRh {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "empresa_id", nullable = false, length = 36)
    private String empresaId;

    @Column(name = "mae_id", nullable = false, length = 36)
    private String maeId;

    @Column(name = "remetente_nome", nullable = false, length = 150)
    private String remetenteNome;

    @Column(length = 100)
    private String departamento;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(nullable = false, length = 160)
    private String assunto;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String mensagem;

    @Builder.Default
    @Column(nullable = false)
    private Boolean anonima = false;

    @Builder.Default
    @Column(nullable = false, length = 30)
    private String status = "PENDENTE";

    @Column(name = "resposta_rh", columnDefinition = "TEXT")
    private String respostaRh;

    @CreationTimestamp
    @Column(name = "data_envio", updatable = false)
    private LocalDateTime dataEnvio;

    @Column(name = "data_resposta")
    private LocalDateTime dataResposta;
}
