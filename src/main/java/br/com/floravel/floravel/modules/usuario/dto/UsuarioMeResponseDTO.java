package br.com.floravel.floravel.modules.usuario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UsuarioMeResponseDTO {
    private String usuarioId;
    private String perfilId;
    private String codigoPublico;
    private String nome;
    private String email;
    private String fotoUrl;
    private String tipoPerfil;
    private String empresaId;
}
