package br.com.floravel.floravel.modules.auth.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponseDTO {

    private String usuarioId;
    private String perfilId;
    private String codigoPublico;
    private String nome;
    private String email;
    private String tipoPerfil;
    private Boolean emailVerificado;
    private String empresaId;
    private String tokenSessao;
    private String mensagem;
}
