package br.com.floravel.floravel.modules.mae.controller;

import br.com.floravel.floravel.modules.mae.model.Mae;
import br.com.floravel.floravel.modules.mae.model.ResgateFlor;
import br.com.floravel.floravel.modules.mae.repository.MaeRepository;
import br.com.floravel.floravel.modules.mae.repository.ResgateFlorRepository;
import br.com.floravel.floravel.shared.security.JwtAuthInterceptor;
import br.com.floravel.floravel.shared.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/maes")
@RequiredArgsConstructor
public class FloresController {

    private static final String VOUCHER_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MaeRepository maeRepository;
    private final ResgateFlorRepository resgateFlorRepository;

    private Mae resolverMaeAutorizada(String maeId, HttpServletRequest request) {
        JwtService.JwtClaims claims = (JwtService.JwtClaims) request.getAttribute(JwtAuthInterceptor.ATTR_JWT_CLAIMS);
        if (claims == null || !"MAE".equalsIgnoreCase(claims.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso restrito ao Espaço da Mãe.");
        }
        if (!maeId.equals(claims.getPerfilId()) && !maeId.equals(claims.getUsuarioId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você só pode acessar o seu próprio saldo de flores.");
        }

        return maeRepository.findById(maeId)
                .or(() -> maeRepository.findByUsuarioId(maeId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil de mãe não encontrado."));
    }

    @GetMapping("/{maeId}/flores")
    public ResponseEntity<Map<String, Object>> obterSaldoEResgates(
            @PathVariable String maeId,
            HttpServletRequest request
    ) {
        Mae mae = resolverMaeAutorizada(maeId, request);
        List<ResgateFlor> resgates = resgateFlorRepository.findByMaeIdOrderByDataResgateDesc(mae.getId());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("saldoFlores", mae.getSaldoFlores() != null ? mae.getSaldoFlores() : 0);
        body.put("resgates", resgates);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{maeId}/flores/ganhar")
    @Transactional
    public ResponseEntity<Map<String, Object>> ganharFlores(
            @PathVariable String maeId,
            @RequestBody(required = false) Map<String, Object> payload,
            HttpServletRequest request
    ) {
        Mae mae = resolverMaeAutorizada(maeId, request);
        int qtd = 1;
        if (payload != null && payload.get("quantidade") instanceof Number num) {
            qtd = num.intValue();
        }
        if (qtd < 1 || qtd > 10) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantidade deve estar entre 1 e 10 flores.");
        }

        int atual = mae.getSaldoFlores() != null ? mae.getSaldoFlores() : 0;
        mae.setSaldoFlores(atual + qtd);
        maeRepository.save(mae);

        return ResponseEntity.ok(Map.of("saldoFlores", mae.getSaldoFlores()));
    }

    @PostMapping("/{maeId}/flores/resgatar")
    @Transactional
    public ResponseEntity<Map<String, Object>> resgatarRecompensa(
            @PathVariable String maeId,
            @RequestBody Map<String, Object> payload,
            HttpServletRequest request
    ) {
        Mae mae = resolverMaeAutorizada(maeId, request);
        String recompensaId = payload.get("recompensaId") != null ? String.valueOf(payload.get("recompensaId")).trim() : "";
        String titulo = payload.get("titulo") != null ? String.valueOf(payload.get("titulo")).trim() : "";
        int custo = payload.get("custo") instanceof Number num ? num.intValue() : 0;

        if (recompensaId.isBlank() || titulo.isBlank() || custo <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dados da recompensa inválidos.");
        }

        int atual = mae.getSaldoFlores() != null ? mae.getSaldoFlores() : 0;
        if (atual < custo) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Saldo de flores insuficiente para este resgate.");
        }

        mae.setSaldoFlores(atual - custo);
        maeRepository.save(mae);

        ResgateFlor resgate = ResgateFlor.builder()
                .maeId(mae.getId())
                .recompensaId(recompensaId.length() > 60 ? recompensaId.substring(0, 60) : recompensaId)
                .titulo(titulo.length() > 160 ? titulo.substring(0, 160) : titulo)
                .custo(custo)
                .codigoVoucher(gerarCodigoVoucher())
                .build();
        resgate = resgateFlorRepository.save(resgate);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("saldoFlores", mae.getSaldoFlores());
        resp.put("resgate", resgate);
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    private String gerarCodigoVoucher() {
        StringBuilder sb = new StringBuilder("FLR-");
        for (int i = 0; i < 6; i++) {
            sb.append(VOUCHER_CHARS.charAt(RANDOM.nextInt(VOUCHER_CHARS.length())));
        }
        return sb.toString();
    }
}
