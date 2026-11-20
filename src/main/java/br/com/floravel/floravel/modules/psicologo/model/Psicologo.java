package br.com.floravel.floravel.modules.psicologo.model;

import br.com.floravel.floravel.shared.persistence.JsonStringListConverter;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "psicologos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Psicologo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @OneToOne(cascade = CascadeType.ALL, optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    @Column(name = "foto_url", length = 500)
    private String fotoUrl;

    @Column(nullable = false, unique = true, length = 50)
    private String crp;

    @Column(length = 150)
    private String especialidade;

    @Column(length = 150)
    private String abordagem;

    @Column(columnDefinition = "TEXT")
    private String biografia;

    @Column(name = "valor_consulta", precision = 10, scale = 2)
    private BigDecimal valorConsulta;

    @Builder.Default
    @Convert(converter = JsonStringListConverter.class)
    @Column(name = "graduacoes", columnDefinition = "TEXT")
    private List<String> graduacoes = new ArrayList<>();

    @Builder.Default
    @Convert(converter = JsonStringListConverter.class)
    @Column(name = "dias_disponiveis", columnDefinition = "TEXT")
    private List<String> diasDisponiveis = new ArrayList<>();

    @Builder.Default
    @Convert(converter = JsonStringListConverter.class)
    @Column(name = "horarios_disponiveis", columnDefinition = "TEXT")
    private List<String> horariosDisponiveis = new ArrayList<>();

    @Builder.Default
    @Column(name = "duracao_sessao_minutos")
    private Integer duracaoSessaoMinutos = 50;

    @Builder.Default
    @Column(name = "recorrencia_semanal")
    private Boolean recorrenciaSemanal = true;

    @Column(name = "modalidade_vaga", length = 150)
    private String modalidadeVaga;

    @Builder.Default
    @Convert(converter = JsonStringListConverter.class)
    @Column(name = "medalhas_conquistadas", columnDefinition = "TEXT")
    private List<String> medalhasConquistadas = new ArrayList<>();

    @Column(name = "patente_destaque", length = 100)
    private String patenteDestaque;

    @Builder.Default
    @Column(name = "maes_atendidas_count")
    private Integer maesAtendidasCount = 0;

    @Builder.Default
    @Column(name = "estrelas_recebidas_count")
    private Integer estrelasRecebidasCount = 0;

    @Builder.Default
    @Column(name = "rodas_conduzidas_count")
    private Integer rodasConduzidasCount = 0;

    @Builder.Default
    @Column(name = "atendimentos_sociais_count")
    private Integer atendimentosSociaisCount = 0;
}
