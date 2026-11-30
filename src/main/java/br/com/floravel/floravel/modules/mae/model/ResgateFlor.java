package br.com.floravel.floravel.modules.mae.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "resgates_flores",
    indexes = {
        @Index(name = "idx_resgates_mae", columnList = "mae_id, data_resgate")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResgateFlor {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "mae_id", nullable = false, length = 36)
    private String maeId;

    @Column(name = "recompensa_id", nullable = false, length = 60)
    private String recompensaId;

    @Column(nullable = false, length = 160)
    private String titulo;

    @Column(nullable = false)
    private Integer custo;

    @Column(name = "codigo_voucher", nullable = false, unique = true, length = 24)
    private String codigoVoucher;

    @CreationTimestamp
    @Column(name = "data_resgate", updatable = false)
    private LocalDateTime dataResgate;
}
