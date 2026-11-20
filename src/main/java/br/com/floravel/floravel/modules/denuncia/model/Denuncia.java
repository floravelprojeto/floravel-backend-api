package br.com.floravel.floravel.modules.denuncia.model;

import br.com.floravel.floravel.shared.security.AesGcmAttributeConverter;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "denuncias",
    indexes = {
        @Index(name = "idx_denuncias_status", columnList = "status"),
        @Index(name = "idx_denuncia_alvo_data", columnList = "denunciado_usuario_id, data_denuncia"),
        @Index(name = "idx_denuncia_sala_alvo_data", columnList = "sala_id, denunciado_usuario_id, data_denuncia")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Denuncia {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "denunciante_usuario_id", nullable = false)
    private Usuario denunciante;

    @Column(name = "denunciado_usuario_id", length = 36)
    private String denunciadoUsuarioId;

    @Column(name = "denunciado_codigo_publico", length = 20)
    private String denunciadoCodigoPublico;

    @Column(name = "sala_id", length = 36)
    private String salaId;

    @Column(nullable = false, length = 50)
    private String motivo;

    @Convert(converter = AesGcmAttributeConverter.class)
    @Column(name = "o_que_fez", nullable = false, columnDefinition = "TEXT")
    private String oQueFez;

    @Convert(converter = AesGcmAttributeConverter.class)
    @Column(name = "o_que_sentiu", nullable = false, columnDefinition = "TEXT")
    private String oQueSentiu;

    @Builder.Default
    @Column(name = "bloquear_usuario", nullable = false)
    private Boolean bloquearUsuario = true;

    @Builder.Default
    @Column(nullable = false, length = 30)
    private String status = "PENDENTE";

    @CreationTimestamp
    @Column(name = "data_denuncia", updatable = false)
    private LocalDateTime dataDenuncia;
}
