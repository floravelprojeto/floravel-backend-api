package br.com.floravel.floravel.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OAuthGoogleRequestDTO {

    @NotBlank(message = "O token de identidade Google (idToken) é obrigatório.")
    private String idToken;

    @Builder.Default
    private String tipoPerfil = "MAE";
}
