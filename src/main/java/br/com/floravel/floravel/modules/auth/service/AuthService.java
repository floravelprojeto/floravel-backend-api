package br.com.floravel.floravel.modules.auth.service;

import br.com.floravel.floravel.modules.auth.client.GoogleOAuthClient;
import br.com.floravel.floravel.modules.auth.dto.ConfirmarEmailRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.ConfirmarEmailResponseDTO;
import br.com.floravel.floravel.modules.auth.dto.EsqueciSenhaRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.EsqueciSenhaResponseDTO;
import br.com.floravel.floravel.modules.auth.dto.LoginRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.LoginResponseDTO;
import br.com.floravel.floravel.modules.auth.dto.OAuthGoogleRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.RedefinirSenhaRequestDTO;
import br.com.floravel.floravel.modules.auth.dto.RedefinirSenhaResponseDTO;
import br.com.floravel.floravel.modules.auth.dto.ReenviarCodigoRequestDTO;
import br.com.floravel.floravel.modules.auth.exception.CodigoExpiradoException;
import br.com.floravel.floravel.modules.auth.exception.CodigoInvalidoException;
import br.com.floravel.floravel.modules.auth.model.TokenConfirmacaoEmail;
import br.com.floravel.floravel.modules.auth.model.TokenRecuperacaoSenha;
import br.com.floravel.floravel.modules.auth.repository.TokenConfirmacaoEmailRepository;
import br.com.floravel.floravel.modules.auth.repository.TokenRecuperacaoSenhaRepository;
import br.com.floravel.floravel.modules.mae.model.Mae;
import br.com.floravel.floravel.modules.mae.repository.MaeRepository;
import br.com.floravel.floravel.modules.psicologo.model.Psicologo;
import br.com.floravel.floravel.modules.psicologo.repository.PsicologoRepository;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.shared.security.JwtService;
import br.com.floravel.floravel.shared.util.CodigoPublicoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final TokenConfirmacaoEmailRepository tokenRepository;
    private final TokenRecuperacaoSenhaRepository tokenRecuperacaoSenhaRepository;
    private final UsuarioRepository usuarioRepository;
    private final MaeRepository maeRepository;
    private final PsicologoRepository psicologoRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final GoogleOAuthClient googleOAuthClient;
    private final JwtService jwtService;

    private static final int TEMPO_EXPIRACAO_MINUTOS = 15;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public void gerarEEnviarCodigoConfirmacao(Usuario usuario) {
        // Invalida tokens anteriores não utilizados
        tokenRepository.invalidarTokensAnteriores(usuario);

        // Gera código numérico seguro de 6 dígitos (000000 - 999999)
        String codigo = String.format("%06d", secureRandom.nextInt(1_000_000));

        TokenConfirmacaoEmail token = TokenConfirmacaoEmail.builder()
                .usuario(usuario)
                .codigo(codigo)
                .dataExpiracao(LocalDateTime.now().plusMinutes(TEMPO_EXPIRACAO_MINUTOS))
                .usado(false)
                .build();

        tokenRepository.save(token);

        // Disparo de e-mail assíncrono
        emailService.enviarCodigoConfirmacao(usuario.getEmail(), usuario.getNome(), codigo);
    }

    @Transactional
    public ConfirmarEmailResponseDTO confirmarEmail(ConfirmarEmailRequestDTO dto) {
        String emailNormalizado = dto.getEmail().trim().toLowerCase();

        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new RegraDeNegocioException("Usuário não encontrado para o e-mail informado."));

        if (Boolean.TRUE.equals(usuario.getEmailVerificado())) {
            return ConfirmarEmailResponseDTO.builder()
                    .verificado(true)
                    .mensagem("Este e-mail já se encontra confirmado.")
                    .email(emailNormalizado)
                    .build();
        }

        TokenConfirmacaoEmail token = tokenRepository
                .findFirstByUsuarioEmailAndCodigoAndUsadoFalseOrderByDataCriacaoDesc(emailNormalizado, dto.getCodigo().trim())
                .orElseThrow(() -> new CodigoInvalidoException("Código de confirmação incorreto ou já utilizado."));

        if (token.isExpirado()) {
            throw new CodigoExpiradoException("Este código expirou. Por favor, solicite o reenvio de um novo código.");
        }

        token.setUsado(true);
        usuario.setEmailVerificado(true);

        tokenRepository.save(token);
        usuarioRepository.save(usuario);

        emailService.enviarEmailBoasVindas(usuario.getEmail(), usuario.getNome());
        log.info("E-mail {} verificado com sucesso pelo usuário ID {}", emailNormalizado, usuario.getId());

        return ConfirmarEmailResponseDTO.builder()
                .verificado(true)
                .mensagem("E-mail confirmado com sucesso! Sua conta Florável está pronta para uso.")
                .email(emailNormalizado)
                .build();
    }

    @Transactional
    public ConfirmarEmailResponseDTO reenviarCodigo(ReenviarCodigoRequestDTO dto) {
        String emailNormalizado = dto.getEmail().trim().toLowerCase();

        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new RegraDeNegocioException("Usuário não cadastrado na plataforma."));

        if (Boolean.TRUE.equals(usuario.getEmailVerificado())) {
            return ConfirmarEmailResponseDTO.builder()
                    .verificado(true)
                    .mensagem("Seu e-mail já está validado e confirmado.")
                    .email(emailNormalizado)
                    .build();
        }

        gerarEEnviarCodigoConfirmacao(usuario);

        return ConfirmarEmailResponseDTO.builder()
                .verificado(false)
                .mensagem("Um novo código de confirmação de 6 dígitos foi enviado para o seu e-mail.")
                .email(emailNormalizado)
                .build();
    }

    @Transactional
    public EsqueciSenhaResponseDTO solicitarRecuperacaoSenha(EsqueciSenhaRequestDTO dto) {
        String emailNormalizado = dto.getEmail() != null ? dto.getEmail().trim().toLowerCase() : "";

        usuarioRepository.findByEmail(emailNormalizado).ifPresent(usuario -> {
            tokenRecuperacaoSenhaRepository.invalidarTokensAnteriores(usuario);

            String codigo = String.format("%06d", secureRandom.nextInt(1_000_000));

            TokenRecuperacaoSenha token = TokenRecuperacaoSenha.builder()
                    .usuario(usuario)
                    .codigoHash(passwordEncoder.encode(codigo))
                    .dataExpiracao(LocalDateTime.now().plusMinutes(TEMPO_EXPIRACAO_MINUTOS))
                    .usado(false)
                    .build();

            tokenRecuperacaoSenhaRepository.save(token);
            emailService.enviarCodigoRecuperacaoSenha(usuario.getEmail(), usuario.getNome(), codigo);
        });

        return EsqueciSenhaResponseDTO.builder()
                .mensagem("Se o e-mail informado estiver cadastrado, enviaremos um código de 6 dígitos para redefinição de senha.")
                .email(emailNormalizado)
                .expiracaoMinutos(TEMPO_EXPIRACAO_MINUTOS)
                .build();
    }

    @Transactional
    public RedefinirSenhaResponseDTO redefinirSenha(RedefinirSenhaRequestDTO dto) {
        String emailNormalizado = dto.getEmail() != null ? dto.getEmail().trim().toLowerCase() : "";
        String codigoLimpo = dto.getCodigo() != null ? dto.getCodigo().trim() : "";

        TokenRecuperacaoSenha token = tokenRecuperacaoSenhaRepository
                .findFirstByUsuarioEmailAndUsadoFalseOrderByDataCriacaoDescIdDesc(emailNormalizado)
                .orElseThrow(() -> new CodigoInvalidoException("Código de recuperação incorreto ou já utilizado."));

        if (!passwordEncoder.matches(codigoLimpo, token.getCodigoHash())) {
            throw new CodigoInvalidoException("Código de recuperação incorreto ou já utilizado.");
        }

        if (token.isExpirado()) {
            throw new CodigoExpiradoException("Este código de recuperação expirou. Solicite um novo código.");
        }

        String usuarioId = token.getUsuario().getId();
        int atualizados = tokenRecuperacaoSenhaRepository.consumirTokenAtomicamente(token.getId());
        if (atualizados != 1) {
            throw new CodigoInvalidoException("Código de recuperação incorreto ou já utilizado.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new CodigoInvalidoException("Código de recuperação incorreto ou já utilizado."));
        usuario.setSenha(passwordEncoder.encode(dto.getNovaSenha()));
        usuarioRepository.save(usuario);

        tokenRecuperacaoSenhaRepository.invalidarTokensAnteriores(usuario);
        log.info("Senha redefinida com sucesso para o usuário ID {}", usuarioId);

        return RedefinirSenhaResponseDTO.builder()
                .redefinida(true)
                .mensagem("Senha redefinida com sucesso! Você já pode fazer login com sua nova senha.")
                .email(emailNormalizado)
                .build();
    }

    @Transactional(readOnly = true)
    public LoginResponseDTO autenticar(LoginRequestDTO dto) {
        String emailNormalizado = dto.getEmail().trim().toLowerCase();

        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new RegraDeNegocioException("Credenciais inválidas: e-mail ou senha incorretos."));

        boolean senhaValida = dto.getSenha() != null
                && dto.getSenha().getBytes(StandardCharsets.UTF_8).length <= 72
                && passwordEncoder.matches(dto.getSenha(), usuario.getSenha());

        if (!senhaValida) {
            throw new RegraDeNegocioException("Credenciais inválidas: e-mail ou senha incorretos.");
        }

        String perfilId = maeRepository.findByUsuarioEmail(emailNormalizado)
                .map(Mae::getId)
                .orElseGet(() -> psicologoRepository.findByUsuarioEmail(emailNormalizado)
                        .map(Psicologo::getId)
                        .orElse(usuario.getId()));

        String role = usuario.getTipoPerfil() != null ? usuario.getTipoPerfil().name() : "MAE";
        String jwt = jwtService.gerarToken(usuario.getId(), perfilId, usuario.getCodigoPublico(), role);

        return LoginResponseDTO.builder()
                .usuarioId(usuario.getId())
                .perfilId(perfilId)
                .codigoPublico(usuario.getCodigoPublico())
                .nome(usuario.getNome())
                .email(usuario.getEmail())
                .tipoPerfil(role)
                .emailVerificado(Boolean.TRUE.equals(usuario.getEmailVerificado()))
                .empresaId(usuario.getEmpresaId())
                .tokenSessao(jwt)
                .mensagem("Autenticação realizada com sucesso. Bem-vinda à Florável!")
                .build();
    }

    @Transactional
    public LoginResponseDTO autenticarComGoogle(OAuthGoogleRequestDTO dto) {
        GoogleOAuthClient.GoogleUserInfo googleUser = googleOAuthClient.verificarIdToken(dto.getIdToken());
        String email = googleUser.getEmail();

        Usuario usuario = usuarioRepository.findByEmail(email).orElseGet(() -> {
            TipoPerfil perfilDesejado = resolverTipoPerfil(dto.getTipoPerfil());
            Usuario novo = Usuario.builder()
                    .nome(googleUser.getNome())
                    .email(email)
                    .senha(passwordEncoder.encode("OAUTH2_" + UUID.randomUUID()))
                    .fotoUrl(googleUser.getFotoUrl())
                    .tipoPerfil(perfilDesejado)
                    .emailVerificado(true)
                    .codigoPublico(CodigoPublicoUtil.gerarCodigoPublico())
                    .build();

            if (perfilDesejado == TipoPerfil.MAE) {
                Mae mae = Mae.builder().usuario(novo).build();
                return maeRepository.save(mae).getUsuario();
            } else if (perfilDesejado == TipoPerfil.PSICOLOGO) {
                Psicologo psi = Psicologo.builder()
                        .usuario(novo)
                        .crp("PENDENTE-" + novo.getCodigoPublico())
                        .fotoUrl(googleUser.getFotoUrl())
                        .especialidade("Psicologia Perinatal")
                        .build();
                return psicologoRepository.save(psi).getUsuario();
            }
            return usuarioRepository.save(novo);
        });

        if (usuario.getCodigoPublico() == null || usuario.getCodigoPublico().isBlank()) {
            usuario.setCodigoPublico(CodigoPublicoUtil.gerarCodigoPublico());
            usuario = usuarioRepository.save(usuario);
        }
        final String fallbackUsuarioId = usuario.getId();

        String perfilId = maeRepository.findByUsuarioEmail(email)
                .map(Mae::getId)
                .orElseGet(() -> psicologoRepository.findByUsuarioEmail(email)
                        .map(Psicologo::getId)
                        .orElse(fallbackUsuarioId));

        String role = usuario.getTipoPerfil() != null ? usuario.getTipoPerfil().name() : "MAE";
        String jwt = jwtService.gerarToken(usuario.getId(), perfilId, usuario.getCodigoPublico(), role);

        return LoginResponseDTO.builder()
                .usuarioId(usuario.getId())
                .perfilId(perfilId)
                .codigoPublico(usuario.getCodigoPublico())
                .nome(usuario.getNome())
                .email(usuario.getEmail())
                .tipoPerfil(role)
                .emailVerificado(true)
                .empresaId(usuario.getEmpresaId())
                .tokenSessao(jwt)
                .mensagem("Login via Google OAuth2 realizado com sucesso!")
                .build();
    }

    private TipoPerfil resolverTipoPerfil(String raw) {
        if (raw == null || raw.isBlank()) return TipoPerfil.MAE;
        String norm = raw.trim().toUpperCase();
        if (norm.contains("TERAPEUTA") || norm.contains("PSICOLOG")) return TipoPerfil.PSICOLOGO;
        if (norm.contains("RH")) return TipoPerfil.RH;
        return TipoPerfil.MAE;
    }
}
