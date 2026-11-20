package br.com.floravel.floravel.shared.security;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * Interceptor de autenticação e autorização baseada em JWT HS256 + Papéis (MAE / PSICOLOGO / RH)
 * com proteção anti-IDOR em rotas sensíveis.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_JWT_CLAIMS = "FLORAVEL_JWT_CLAIMS";

    private final JwtService jwtService;

    @Value("${floravel.security.enforce-auth:true}")
    private boolean enforceAuth;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if (!enforceAuth) {
            return true;
        }

        if (request.getDispatcherType() == DispatcherType.ASYNC || request.getDispatcherType() == DispatcherType.ERROR) {
            return true;
        }

        String method = request.getMethod();
        if (HttpMethod.OPTIONS.matches(method)) {
            return true;
        }

        String path = request.getRequestURI();
        if (ehRotaPublica(method, path)) {
            if ("GET".equalsIgnoreCase(method) && path != null && path.matches("^/api/sala-ao-vivo/[^/]+/eventos$")) {
                String queryToken = request.getParameter("token");
                if (queryToken != null && !queryToken.trim().isEmpty()) {
                    JwtService.JwtClaims claims = jwtService.validarToken(queryToken.trim());
                    if (claims != null) {
                        request.setAttribute(ATTR_JWT_CLAIMS, claims);
                    }
                }
            }
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            escreverErro(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Não Autorizado", "Token de autenticação Bearer ausente.");
            return false;
        }

        String token = authHeader.substring(7).trim();
        JwtService.JwtClaims claims = jwtService.validarToken(token);
        if (claims == null) {
            escreverErro(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Token Inválido", "Sua sessão expirou ou o token JWT é inválido.");
            return false;
        }

        request.setAttribute(ATTR_JWT_CLAIMS, claims);

        // Regras de autorização por papel + proteção anti-IDOR
        String role = claims.getRole() != null ? claims.getRole().toUpperCase() : "";

        // 1. Listagem global de mães ou sinalização clínica ECA Art. 17 -> apenas PSICOLOGO ou RH
        if ("GET".equalsIgnoreCase(method) && "/api/maes".equals(path)) {
            if (!"PSICOLOGO".equals(role) && !"RH".equals(role)) {
                escreverErro(response, HttpServletResponse.SC_FORBIDDEN,
                        "Acesso Negado", "Apenas profissionais credenciadas podem consultar a listagem geral.");
                return false;
            }
        }
        if ("PATCH".equalsIgnoreCase(method) && path.matches("^/api/maes/[^/]+/sinalizar-menor$")) {
            if (!"PSICOLOGO".equals(role)) {
                escreverErro(response, HttpServletResponse.SC_FORBIDDEN,
                        "Acesso Negado", "Apenas psicólogas podem registrar sinalização clínica ECA.");
                return false;
            }
        }

        // 2. Edição/exclusão de perfil da mãe -> apenas a própria mãe (ou psicóloga/admin autorizado)
        if (("PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method)) && path.matches("^/api/maes/[^/]+$")) {
            String targetId = path.substring(path.lastIndexOf('/') + 1);
            if ("MAE".equals(role) && !targetId.equals(claims.getPerfilId()) && !targetId.equals(claims.getUsuarioId())) {
                escreverErro(response, HttpServletResponse.SC_FORBIDDEN,
                        "Acesso Negado", "Você só pode alterar ou excluir a própria conta.");
                return false;
            }
        }

        // 3. Atualização de perfil/agenda da psicóloga -> apenas a própria psicóloga dona do ID
        if ("PUT".equalsIgnoreCase(method) && path.startsWith("/api/psicologos/")) {
            if (!"PSICOLOGO".equals(role)) {
                escreverErro(response, HttpServletResponse.SC_FORBIDDEN,
                        "Acesso Negado", "Apenas psicólogas podem alterar perfil ou agenda clínica.");
                return false;
            }
            String rest = path.substring("/api/psicologos/".length());
            String targetPsiId = rest.contains("/") ? rest.substring(0, rest.indexOf('/')) : rest;
            if (!targetPsiId.equals(claims.getPerfilId())) {
                escreverErro(response, HttpServletResponse.SC_FORBIDDEN,
                        "Acesso Negado", "Você só pode atualizar o seu próprio perfil ou agenda.");
                return false;
            }
        }

        // 4. Gestão corporativa RH B2B -> apenas RH (exceto ativação de convite pela mãe autenticada)
        if (path.startsWith("/api/rh/") && !"/api/rh/licencas/ativar".equals(path)) {
            if (!"RH".equals(role)) {
                escreverErro(response, HttpServletResponse.SC_FORBIDDEN,
                        "Acesso Negado", "Recurso restrito ao perfil Gestão RH B2B.");
                return false;
            }
        }

        return true;
    }

    private boolean ehRotaPublica(String method, String path) {
        if (path == null) return true;
        if (path.startsWith("/api/auth/")
                || path.startsWith("/api/governo/")
                || path.startsWith("/api/health")
                || path.startsWith("/api/sala-ao-vivo/")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui")
                || "/swagger-ui.html".equals(path)
                || "/error".equals(path)) {
            return true;
        }
        // Cadastro inicial de Mãe e Psicóloga
        if ("POST".equalsIgnoreCase(method) && ("/api/maes".equals(path) || "/api/psicologos".equals(path))) {
            return true;
        }
        // Catálogo público de psicólogas e horários livres para exibição na rede de apoio
        if ("GET".equalsIgnoreCase(method)
                && ("/api/psicologos".equals(path)
                || path.matches("^/api/psicologos/[^/]+$")
                || path.matches("^/api/psicologos/[^/]+/agenda$")
                || path.startsWith("/api/rodas")
                || path.startsWith("/api/feedbacks"))) {
            return true;
        }
        return false;
    }

    private void escreverErro(HttpServletResponse response, int status, String erro, String msg) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        String body = String.format("{\"status\":%d,\"error\":\"%s\",\"message\":\"%s\"}",
                status, erro.replace("\"", "\\\""), msg.replace("\"", "\\\""));
        response.getWriter().write(body);
    }
}
