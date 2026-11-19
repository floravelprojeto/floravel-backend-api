package br.com.floravel.floravel.domain.auth.dto;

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
    private String tokenSessao;
    private String mensagem;
}
