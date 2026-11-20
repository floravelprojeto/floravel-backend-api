package br.com.floravel.floravel.modules.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.nio.charset.StandardCharsets;

@Getter
@Setter
@NoArgsConstructor
@Builder
public class RedefinirSenhaRequestDTO {

    @NotBlank(message = "O e-mail é obrigatório.")
    @Email(message = "Formato de e-mail inválido.")
    private String email;

    @NotBlank(message = "O código de recuperação é obrigatório.")
    @Pattern(regexp = "^\\d{6}$", message = "O código de recuperação deve conter exatamente 6 dígitos numéricos.")
    private String codigo;

    @NotBlank(message = "A nova senha é obrigatória.")
    @Size(min = 6, max = 72, message = "A nova senha deve conter entre 6 e 72 caracteres.")
    private String novaSenha;

    @JsonIgnore
    @AssertTrue(message = "A nova senha deve ter no máximo 72 bytes.")
    public boolean isNovaSenhaDentroDoLimiteBytes() {
        return novaSenha == null || novaSenha.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public RedefinirSenhaRequestDTO(String email, String codigo, String novaSenha) {
        this.email = email != null ? email.trim() : null;
        this.codigo = codigo != null ? codigo.trim() : null;
        this.novaSenha = novaSenha;
    }

    public void setEmail(String email) {
        this.email = email != null ? email.trim() : null;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo != null ? codigo.trim() : null;
    }
}
