package br.com.floravel.floravel.modules.usuario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AtualizarFotoResponseDTO {
    private String usuarioId;
    private String fotoUrl;
    private String mensagem;
}
