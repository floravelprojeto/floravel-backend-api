package br.com.floravel.floravel.modules.psicologo.dto;

import br.com.floravel.floravel.modules.psicologo.model.Psicologo;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PsicologoResponseDTO {

    private String id;
    private String usuarioId;
    private String codigoPublico;
    private String nome;
    private String email;
    private String crp;
    private String especialidade;
    private String abordagem;
    private String telefone;
    private String cidade;
    private String estado;
    private String fotoUrl;
    private String biografia;
    private BigDecimal valorConsulta;
    private List<String> graduacoes;
    private List<String> diasDisponiveis;
    private List<String> horariosDisponiveis;
    private Integer duracaoSessaoMinutos;
    private Boolean recorrenciaSemanal;
    private String modalidadeVaga;
    private List<String> medalhasConquistadas;
    private String patenteDestaque;
    private Integer maesAtendidasCount;
    private Integer estrelasRecebidasCount;
    private Integer rodasConduzidasCount;
    private Integer atendimentosSociaisCount;
    private String diretrizZeroProntuario;

    public static PsicologoResponseDTO fromEntity(Psicologo entity) {
        Usuario u = entity.getUsuario();
        return PsicologoResponseDTO.builder()
                .id(entity.getId())
                .usuarioId(u != null ? u.getId() : null)
                .codigoPublico(u != null ? u.getCodigoPublico() : null)
                .nome(u != null ? u.getNome() : null)
                .email(u != null ? u.getEmail() : null)
                .crp(entity.getCrp())
                .especialidade(entity.getEspecialidade())
                .abordagem(entity.getAbordagem())
                .telefone(u != null ? u.getTelefone() : null)
                .cidade(u != null ? u.getCidade() : null)
                .estado(u != null ? u.getEstado() : null)
                .fotoUrl(entity.getFotoUrl() != null ? entity.getFotoUrl() : (u != null ? u.getFotoUrl() : null))
                .biografia(entity.getBiografia())
                .valorConsulta(entity.getValorConsulta())
                .graduacoes(entity.getGraduacoes() != null ? entity.getGraduacoes() : new ArrayList<>())
                .diasDisponiveis(entity.getDiasDisponiveis() != null ? entity.getDiasDisponiveis() : new ArrayList<>())
                .horariosDisponiveis(entity.getHorariosDisponiveis() != null ? entity.getHorariosDisponiveis() : new ArrayList<>())
                .duracaoSessaoMinutos(entity.getDuracaoSessaoMinutos() != null ? entity.getDuracaoSessaoMinutos() : 50)
                .recorrenciaSemanal(entity.getRecorrenciaSemanal() != null ? entity.getRecorrenciaSemanal() : true)
                .modalidadeVaga(entity.getModalidadeVaga())
                .medalhasConquistadas(entity.getMedalhasConquistadas() != null ? entity.getMedalhasConquistadas() : new ArrayList<>())
                .patenteDestaque(entity.getPatenteDestaque())
                .maesAtendidasCount(entity.getMaesAtendidasCount() != null ? entity.getMaesAtendidasCount() : 0)
                .estrelasRecebidasCount(entity.getEstrelasRecebidasCount() != null ? entity.getEstrelasRecebidasCount() : 0)
                .rodasConduzidasCount(entity.getRodasConduzidasCount() != null ? entity.getRodasConduzidasCount() : 0)
                .atendimentosSociaisCount(entity.getAtendimentosSociaisCount() != null ? entity.getAtendimentosSociaisCount() : 0)
                .diretrizZeroProntuario("Conformidade CFP & LGPD: A Florável atua como ponte de acolhimento e não armazena prontuários eletrônicos de pacientes.")
                .build();
    }
}
