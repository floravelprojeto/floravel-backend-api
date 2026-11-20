package br.com.floravel.floravel.modules.rh.dto;

import br.com.floravel.floravel.modules.rh.model.Empresa;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmpresaResponseDTO {

    private String id;
    private String nome;
    private String cnpj;
    private String status;
    private LocalDateTime dataCadastro;

    public static EmpresaResponseDTO fromEntity(Empresa entity) {
        return EmpresaResponseDTO.builder()
                .id(entity.getId())
                .nome(entity.getNome())
                .cnpj(entity.getCnpj())
                .status(entity.getStatus())
                .dataCadastro(entity.getDataCadastro())
                .build();
    }
}
