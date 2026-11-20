package br.com.floravel.floravel.modules.mae.model;

import br.com.floravel.floravel.shared.security.AesGcmAttributeConverter;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "responsaveis_legais")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResponsavelLegal {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mae_id", nullable = false, unique = true)
    private Mae mae;

    @Column(nullable = false, length = 150)
    private String nome;

    @Convert(converter = AesGcmAttributeConverter.class)
    @Column(nullable = false, length = 255)
    private String cpf;

    @Column(nullable = false, length = 50)
    private String parentesco;

    @Convert(converter = AesGcmAttributeConverter.class)
    @Column(nullable = false, length = 255)
    private String telefone;

    @Convert(converter = AesGcmAttributeConverter.class)
    @Column(length = 255)
    private String email;

    @Builder.Default
    @Column(name = "consentimento_aceito", nullable = false)
    private Boolean consentimentoAceito = true;

    @CreationTimestamp
    @Column(name = "data_consentimento", updatable = false)
    private LocalDateTime dataConsentimento;
}
