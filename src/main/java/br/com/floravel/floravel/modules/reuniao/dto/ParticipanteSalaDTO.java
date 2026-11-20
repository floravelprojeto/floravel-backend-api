package br.com.floravel.floravel.modules.reuniao.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParticipanteSalaDTO {
    private String usuarioId;
    private String perfilId;
    private String nome;
    private String role;
    private String conectadoEm;
}
