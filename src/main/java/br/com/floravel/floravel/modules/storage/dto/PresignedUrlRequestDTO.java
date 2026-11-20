package br.com.floravel.floravel.modules.storage.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PresignedUrlRequestDTO {

    @NotBlank(message = "Nome do arquivo é obrigatório.")
    private String fileName;

    @NotBlank(message = "Content-Type é obrigatório.")
    @Pattern(
            regexp = "^(?i)(image/jpeg|image/png|image/webp)$",
            message = "Tipo de imagem não permitido. Use JPEG, PNG ou WebP."
    )
    private String contentType;

    @NotNull(message = "Tamanho do arquivo é obrigatório.")
    @Min(value = 1, message = "O arquivo não pode estar vazio.")
    @Max(value = 5242880, message = "O arquivo deve ter no máximo 5 MB (5242880 bytes).")
    private Long fileSizeBytes;
}
