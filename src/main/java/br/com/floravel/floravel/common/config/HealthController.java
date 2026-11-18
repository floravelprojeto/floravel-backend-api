package br.com.floravel.floravel.common.config;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    @GetMapping
    public ResponseEntity<Map<String, Object>> healthCheck() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "application", "Florável Backend API",
                "version", "1.0.0-MVP",
                "timestamp", LocalDateTime.now().toString(),
                "swaggerUi", "/swagger-ui.html",
                "openApiSpec", "/v3/api-docs",
                "policies", List.of(
                        "ZERO_PRONTUARIO_CFP_LGPD",
                        "MENORES_13_A_17_DESACOPLADO_ECA_ART_17",
                        "DISJUNTOR_SALA_AO_VIVO_CIRCUIT_BREAKER",
                        "SPLIT_PAGAMENTO_SEM_BITRIBUTACAO",
                        "RH_K_ANONIMATO_MINIMO_5"
                )
        ));
    }
}
