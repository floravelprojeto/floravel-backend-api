package br.com.floravel.floravel.modules.rh.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "licencas_colaboradoras",
    indexes = {
        @Index(name = "idx_licencas_busca", columnList = "empresa_id, status"),
        @Index(name = "idx_licencas_k_anonimato", columnList = "empresa_id, status, departamento")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LicencaColaboradora {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "empresa_id", nullable = false, length = 36)
    private String empresaId;

    @Column(name = "nome_colaboradora", nullable = false, length = 150)
    private String nomeColaboradora;

    @Column(name = "email_corporativo", nullable = false, length = 150)
    private String emailCorporativo;

    @Column(nullable = false, length = 100)
    private String departamento;

    @Builder.Default
    @Column(nullable = false, length = 30)
    private String status = "PENDENTE";

    @Column(name = "token_convite", unique = true, length = 100)
    private String tokenConvite;

    @CreationTimestamp
    @Column(name = "data_convite", updatable = false)
    private LocalDateTime dataConvite;

    @Column(name = "data_ativacao")
    private LocalDateTime dataAtivacao;

    /**
     * Vínculo opcional para portabilidade: a colaboradora pode usar seu e-mail pessoal na conta Mae,
     * mas o RH jamais acessa dados clínicos de triagem desta mãe (Muralha de Fogo LGPD).
     */
    @Column(name = "mae_id", length = 36)
    private String maeId;
}
