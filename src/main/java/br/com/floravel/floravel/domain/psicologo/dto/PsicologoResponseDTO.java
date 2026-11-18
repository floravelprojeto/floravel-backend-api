package br.com.floravel.floravel.domain.psicologo.dto;

import br.com.floravel.floravel.domain.psicologo.Psicologo;
import br.com.floravel.floravel.domain.usuario.Usuario;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PsicologoResponseDTO {

    private String id;
    private String usuarioId;
    private String nome;
    private String email;
    private String crp;
    private String telefone;
    private String cidade;
    private String estado;
    private String fotoUrl;
    private String biografia;
    private BigDecimal valorConsulta;
    private String diretrizZeroProntuario;

    public static PsicologoResponseDTO fromEntity(Psicologo entity) {
        Usuario u = entity.getUsuario();
        return PsicologoResponseDTO.builder()
                .id(entity.getId())
                .usuarioId(u != null ? u.getId() : null)
                .nome(u != null ? u.getNome() : null)
                .email(u != null ? u.getEmail() : null)
                .crp(entity.getCrp())
                .telefone(u != null ? u.getTelefone() : null)
                .cidade(u != null ? u.getCidade() : null)
                .estado(u != null ? u.getEstado() : null)
                .fotoUrl(entity.getFotoUrl() != null ? entity.getFotoUrl() : (u != null ? u.getFotoUrl() : null))
                .biografia(entity.getBiografia())
                .valorConsulta(entity.getValorConsulta())
                .diretrizZeroProntuario("Conformidade CFP & LGPD: A Florável atua como ponte de acolhimento e não armazena prontuários eletrônicos de pacientes.")
                .build();
    }
}
