package br.com.floravel.floravel.modules.storage.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PresignedUrlResponseDTO {
    private String uploadUrl;
    private String publicUrl;
    private String objectKey;
    private int expiresInSeconds;
    private String method;
    private Map<String, String> requiredHeaders;
}
