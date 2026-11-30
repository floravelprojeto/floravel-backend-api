package br.com.floravel.floravel.modules.mae.model;

import br.com.floravel.floravel.modules.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "maes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Mae {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @OneToOne(cascade = CascadeType.ALL, optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(name = "cpf_mascarado", length = 14)
    private String cpfMascarado;

    @Column(name = "cpf_hash", unique = true, length = 64)
    private String cpfHash;

    @Builder.Default
    @Column(name = "identidade_verificada_gov", nullable = false)
    private Boolean identidadeVerificadaGov = false;

    @Builder.Default
    @Column(name = "menor_idade_sinalizada_clinico", nullable = false)
    private Boolean menorIdadeSinalizadaClinico = false;

    @Builder.Default
    @Column(name = "status_salvaguarda", length = 50, nullable = false)
    private String statusSalvaguarda = "REGULAR";

    @Builder.Default
    @Column(name = "saldo_flores", nullable = false)
    private Integer saldoFlores = 12;
}
