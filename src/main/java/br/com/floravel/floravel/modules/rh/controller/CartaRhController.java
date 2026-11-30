package br.com.floravel.floravel.modules.rh.controller;

import br.com.floravel.floravel.modules.mae.model.Mae;
import br.com.floravel.floravel.modules.mae.repository.MaeRepository;
import br.com.floravel.floravel.modules.rh.model.CartaRh;
import br.com.floravel.floravel.modules.rh.model.Empresa;
import br.com.floravel.floravel.modules.rh.model.LicencaColaboradora;
import br.com.floravel.floravel.modules.rh.repository.CartaRhRepository;
import br.com.floravel.floravel.modules.rh.repository.EmpresaRepository;
import br.com.floravel.floravel.modules.rh.repository.LicencaColaboradoraRepository;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.security.JwtAuthInterceptor;
import br.com.floravel.floravel.shared.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CartaRhController {

    private static final Set<String> STATUS_VALIDOS = Set.of("PENDENTE", "EM_ANALISE", "ATENDIDA");

    private final CartaRhRepository cartaRhRepository;
    private final LicencaColaboradoraRepository licencaRepository;
    private final EmpresaRepository empresaRepository;
    private final MaeRepository maeRepository;
    private final UsuarioRepository usuarioRepository;

    private JwtService.JwtClaims extrairClaims(HttpServletRequest request) {
        return (JwtService.JwtClaims) request.getAttribute(JwtAuthInterceptor.ATTR_JWT_CLAIMS);
    }

    private Optional<VinculoCorporativo> resolverVinculoMae(JwtService.JwtClaims claims) {
        if (claims == null) return Optional.empty();

        String maeId = claims.getPerfilId();
        if (maeId != null && !maeId.isBlank()) {
            Optional<LicencaColaboradora> licenca = licencaRepository
                    .findFirstByMaeIdAndStatusOrderByDataAtivacaoDesc(maeId, "ATIVADA");
            if (licenca.isPresent()) {
                LicencaColaboradora l = licenca.get();
                String nomeEmpresa = empresaRepository.findById(l.getEmpresaId())
                        .map(Empresa::getNome)
                        .orElse("Empresa Parceira");
                return Optional.of(new VinculoCorporativo(
                        l.getEmpresaId(),
                        nomeEmpresa,
                        maeId,
                        l.getNomeColaboradora(),
                        l.getDepartamento()
                ));
            }
        }

        if (claims.getUsuarioId() != null && !claims.getUsuarioId().isBlank()) {
            Optional<Usuario> userOpt = usuarioRepository.findById(claims.getUsuarioId());
            if (userOpt.isPresent() && userOpt.get().getEmpresaId() != null && !userOpt.get().getEmpresaId().isBlank()) {
                Usuario u = userOpt.get();
                String resolvedMaeId = (maeId != null && !maeId.isBlank())
                        ? maeId
                        : maeRepository.findByUsuarioId(u.getId()).map(Mae::getId).orElse(u.getId());
                String nomeEmpresa = empresaRepository.findById(u.getEmpresaId())
                        .map(Empresa::getNome)
                        .orElse("Empresa Parceira");
                return Optional.of(new VinculoCorporativo(
                        u.getEmpresaId(),
                        nomeEmpresa,
                        resolvedMaeId,
                        u.getNome() != null ? u.getNome() : "Colaboradora",
                        "Geral"
                ));
            }
        }

        return Optional.empty();
    }

    @GetMapping("/corporativo/cartas/minhas")
    public ResponseEntity<Map<String, Object>> listarMinhasCartas(HttpServletRequest request) {
        JwtService.JwtClaims claims = extrairClaims(request);
        if (claims == null || !"MAE".equalsIgnoreCase(claims.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso restrito a mães autenticadas.");
        }

        Optional<VinculoCorporativo> vinculoOpt = resolverVinculoMae(claims);
        if (vinculoOpt.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                    "vinculadaCorporativo", false,
                    "cartas", List.of()
            ));
        }

        VinculoCorporativo v = vinculoOpt.get();
        List<CartaRh> cartas = cartaRhRepository.findByMaeIdOrderByDataEnvioDesc(v.maeId());

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("vinculadaCorporativo", true);
        resp.put("empresaId", v.empresaId());
        resp.put("empresaNome", v.empresaNome());
        resp.put("departamento", v.departamento());
        resp.put("cartas", cartas);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/corporativo/cartas")
    public ResponseEntity<CartaRh> enviarCartaParaRh(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        JwtService.JwtClaims claims = extrairClaims(request);
        if (claims == null || !"MAE".equalsIgnoreCase(claims.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Apenas mães vinculadas ao Florável Corporate podem enviar cartas.");
        }

        VinculoCorporativo v = resolverVinculoMae(claims)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Sua conta ainda não possui licença corporativa ativa vinculada ao RH."
                ));

        String categoria = stringValue(body.get("categoria"), "OUTRO");
        String assunto = stringValue(body.get("assunto"), "");
        String mensagem = stringValue(body.get("mensagem"), "");
        boolean anonima = Boolean.TRUE.equals(body.get("anonima"));

        if (assunto.isBlank() || assunto.length() > 160) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um assunto válido (até 160 caracteres).");
        }
        if (mensagem.isBlank() || mensagem.length() > 4000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escreva a mensagem da sua carta (até 4000 caracteres).");
        }

        CartaRh carta = CartaRh.builder()
                .empresaId(v.empresaId())
                .maeId(v.maeId())
                .remetenteNome(anonima ? "Colaboradora (Anônima)" : v.nomeColaboradora())
                .departamento(v.departamento())
                .categoria(categoria.length() > 80 ? categoria.substring(0, 80) : categoria)
                .assunto(assunto)
                .mensagem(mensagem)
                .anonima(anonima)
                .status("PENDENTE")
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(cartaRhRepository.save(carta));
    }

    @GetMapping("/rh/empresas/{empresaId}/cartas")
    public ResponseEntity<List<CartaRh>> listarCartasEmpresa(
            @PathVariable String empresaId,
            HttpServletRequest request
    ) {
        JwtService.JwtClaims claims = extrairClaims(request);
        validarEmpresaRh(claims, empresaId);
        return ResponseEntity.ok(cartaRhRepository.findByEmpresaIdOrderByDataEnvioDesc(empresaId));
    }

    @PatchMapping("/rh/cartas/{cartaId}/status")
    public ResponseEntity<CartaRh> atualizarStatusCarta(
            @PathVariable String cartaId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        JwtService.JwtClaims claims = extrairClaims(request);
        CartaRh carta = cartaRhRepository.findById(cartaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Carta não encontrada."));

        validarEmpresaRh(claims, carta.getEmpresaId());

        String novoStatus = stringValue(body.get("status"), "").toUpperCase();
        if (!STATUS_VALIDOS.contains(novoStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status inválido. Use PENDENTE, EM_ANALISE ou ATENDIDA.");
        }

        carta.setStatus(novoStatus);
        if (body.containsKey("respostaRh")) {
            String resp = stringValue(body.get("respostaRh"), "");
            carta.setRespostaRh(resp.isBlank() ? null : resp);
        }
        carta.setDataResposta(LocalDateTime.now());
        return ResponseEntity.ok(cartaRhRepository.save(carta));
    }

    private void validarEmpresaRh(JwtService.JwtClaims claims, String empresaId) {
        if (claims == null || !"RH".equalsIgnoreCase(claims.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso restrito ao perfil Gestão RH.");
        }
        Usuario rhUser = usuarioRepository.findById(claims.getUsuarioId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuário RH não encontrado."));
        if (rhUser.getEmpresaId() == null || !rhUser.getEmpresaId().equals(empresaId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem permissão para acessar cartas de outra empresa.");
        }
    }

    private String stringValue(Object raw, String fallback) {
        if (raw == null) return fallback;
        String s = String.valueOf(raw).trim();
        return s.isEmpty() ? fallback : s;
    }

    private record VinculoCorporativo(
            String empresaId,
            String empresaNome,
            String maeId,
            String nomeColaboradora,
            String departamento
    ) {}
}
