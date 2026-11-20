package br.com.floravel.floravel.modules.usuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AtualizarFotoRequestDTO {

    @NotBlank(message = "URL da foto é obrigatória.")
    @Size(max = 500, message = "URL da foto deve ter no máximo 500 caracteres.")
    @Pattern(
            regexp = "^(https?://|/img/).+",
            message = "URL da foto deve ser uma URL HTTP/HTTPS válida."
    )
    private String fotoUrl;
}
