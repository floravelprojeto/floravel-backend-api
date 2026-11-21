package br.com.floravel.floravel.modules.auth.service;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Slf4j
@Service
public class EmailService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Autowired(required = false)
    private AwsLambdaEmailDispatcher lambdaDispatcher;

    @Value("${floravel.mail.from:nao-responda@floravel.com.br}")
    private String remetente;

    @Async
    public void enviarCodigoConfirmacao(String destinatario, String nome, String codigo) {
        log.info("Disparando código de verificação para {}", destinatario);
        String html = gerarTemplateEmailHtml(nome, codigo);
        enviarEmailHtml(
                destinatario,
                "🌸 Florável - Seu código de confirmação: " + (codigo != null ? codigo : ""),
                html,
                "E-mail de confirmação",
                () -> logDevFallback(destinatario, codigo, "Confirmação de E-mail", mailSender == null ? "JavaMailSender não instanciado." : "Falha no envio via SMTP.")
        );
    }

    @Async
    public void enviarCodigoRecuperacaoSenha(String destinatario, String nome, String codigo) {
        log.info("Disparando código de recuperação de senha para {}", destinatario);
        String html = gerarTemplateRecuperacaoSenhaHtml(nome, codigo);
        enviarEmailHtml(
                destinatario,
                "🔐 Florável - Código para redefinição de senha",
                html,
                "E-mail de recuperação de senha",
                () -> logDevFallback(destinatario, codigo, "Recuperação de Senha", mailSender == null ? "JavaMailSender não instanciado." : "Falha no envio via SMTP.")
        );
    }

    @Async
    public void enviarEmailBoasVindas(String destinatario, String nome) {
        log.info("Disparando e-mail de boas-vindas para {}", destinatario);
        String html = gerarTemplateBoasVindasHtml(nome);
        enviarEmailHtml(
                destinatario,
                "🌸 Bem-vinda à Florável! Seu cadastro foi confirmado",
                html,
                "E-mail de boas-vindas",
                () -> logDevBoasVindasFallback(destinatario, nome, mailSender == null ? "JavaMailSender não instanciado." : "Falha no envio via SMTP.")
        );
    }

    private void enviarEmailHtml(String destinatario, String assunto, String html, String tipoEmail, Runnable devFallback) {
        if (destinatario == null || destinatario.isBlank()) {
            devFallback.run();
            return;
        }

        // 1. Tentar envio assíncrono via AWS Lambda se estiver habilitada e configurada
        if (lambdaDispatcher != null && lambdaDispatcher.isConfigured()) {
            boolean despachado = lambdaDispatcher.dispararEmailViaLambda(tipoEmail, destinatario, "", "", assunto, html);
            if (despachado) {
                log.info("[AWS LAMBDA] {} despachado para função serverless com sucesso.", tipoEmail);
                return;
            }
            log.info("[AWS LAMBDA] Fallback para envio SMTP tradicional.");
        }

        // 2. Envio via SMTP tradicional (JavaMailSender)
        if (mailSender == null) {
            devFallback.run();
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(remetente, "Florável - Acolhimento Materno");
            helper.setTo(destinatario);
            helper.setSubject(assunto);
            helper.setText(html, true);

            mailSender.send(message);
            log.info("{} enviado com sucesso via SMTP para: {}", tipoEmail, destinatario);
        } catch (Exception e) {
            log.warn("Falha no envio de {} via SMTP ({}: {}). Ativando fallback de desenvolvimento.",
                    tipoEmail, e.getClass().getSimpleName(), e.getMessage());
            devFallback.run();
        }
    }

    private void logDevFallback(String destinatario, String codigo, String finalidade, String motivo) {
        log.info("""
                
                ========================================================================================
                [FLORÁVEL EMAIL - DEV / DEMO DAY FALLBACK]
                Finalidade: {}
                Destinatário: {}
                Código Temporário: [ {} ] (Expira em 15 minutos)
                Motivo/Status SMTP: {}
                ========================================================================================
                """, finalidade, destinatario, codigo, motivo);
    }

    private void logDevBoasVindasFallback(String destinatario, String nome, String motivo) {
        log.info("""
                
                ========================================================================================
                [FLORÁVEL EMAIL - DEV / DEMO DAY FALLBACK]
                Finalidade: Boas-vindas pós-confirmação
                Destinatário: {} ({})
                Motivo/Status SMTP: {}
                ========================================================================================
                """, destinatario, nome != null ? nome : "Usuária", motivo);
    }

    private String escaparNome(String nome, String fallback) {
        String base = (nome != null && !nome.isBlank()) ? nome.trim() : fallback;
        return HtmlUtils.htmlEscape(base);
    }

    private String gerarTemplateEmailHtml(String nome, String codigo) {
        String nomeExibicao = escaparNome(nome, "Mãe");

        return """
                <!DOCTYPE html>
                <html lang="pt-BR">
                <head>
                  <meta charset="UTF-8">
                  <style>
                    body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #FAF7F5; margin: 0; padding: 24px; color: #2D3748; }
                    .container { max-width: 520px; margin: 0 auto; background-color: #ffffff; border-radius: 16px; padding: 36px; border: 1px solid #EAE3DE; box-shadow: 0 4px 12px rgba(0,0,0,0.03); }
                    .header { text-align: center; padding-bottom: 20px; border-bottom: 1px solid #F0EAE5; }
                    .brand { font-size: 28px; font-weight: bold; color: #2D5A43; letter-spacing: -0.5px; }
                    .subtitle { font-size: 13px; color: #7A8B7B; margin-top: 4px; }
                    .content { padding: 24px 0; text-align: center; }
                    .greeting { font-size: 19px; font-weight: 600; color: #2D5A43; margin-bottom: 12px; }
                    .message { font-size: 15px; line-height: 1.6; color: #4A5568; margin-bottom: 20px; }
                    .code-box { background-color: #F4F7F4; border: 2px dashed #2D5A43; border-radius: 12px; padding: 18px; margin: 24px 0; }
                    .code { font-size: 36px; font-weight: 800; color: #2D5A43; letter-spacing: 8px; font-family: monospace; }
                    .expiration { font-size: 13px; color: #8C7872; margin-top: 8px; }
                    .footer { text-align: center; font-size: 12px; color: #A0AEC0; padding-top: 20px; border-top: 1px solid #F0EAE5; }
                  </style>
                </head>
                <body>
                  <div class="container">
                    <div class="header">
                      <div class="brand">florável</div>
                      <div class="subtitle">Cuidado & Acolhimento Materno</div>
                    </div>
                    <div class="content">
                      <div class="greeting">Olá, %s! 🌸</div>
                      <div class="message">
                        Ficamos muito felizes em ter você aqui no Florável! Para confirmar seu e-mail e ativar o seu acesso com segurança, utilize o código de 6 dígitos abaixo:
                      </div>
                      <div class="code-box">
                        <div class="code">%s</div>
                        <div class="expiration">⏱️ Este código expira em 15 minutos.</div>
                      </div>
                      <div class="message" style="font-size: 13px; color: #718096;">
                        Se você não solicitou este cadastro no Florável, por favor ignore este e-mail.
                      </div>
                    </div>
                    <div class="footer">
                      Florável © 2026 • Apoio e acolhimento para mães em todos os momentos.
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(nomeExibicao, codigo != null ? HtmlUtils.htmlEscape(codigo) : "");
    }

    private String gerarTemplateRecuperacaoSenhaHtml(String nome, String codigo) {
        String nomeExibicao = escaparNome(nome, "Usuária");

        return """
                <!DOCTYPE html>
                <html lang="pt-BR">
                <head>
                  <meta charset="UTF-8">
                  <style>
                    body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #FAF7F5; margin: 0; padding: 24px; color: #2D3748; }
                    .container { max-width: 520px; margin: 0 auto; background-color: #ffffff; border-radius: 16px; padding: 36px; border: 1px solid #EAE3DE; box-shadow: 0 4px 12px rgba(0,0,0,0.03); }
                    .header { text-align: center; padding-bottom: 20px; border-bottom: 1px solid #F0EAE5; }
                    .brand { font-size: 28px; font-weight: bold; color: #2D5A43; letter-spacing: -0.5px; }
                    .subtitle { font-size: 13px; color: #7A8B7B; margin-top: 4px; }
                    .content { padding: 24px 0; text-align: center; }
                    .greeting { font-size: 19px; font-weight: 600; color: #2D5A43; margin-bottom: 12px; }
                    .message { font-size: 15px; line-height: 1.6; color: #4A5568; margin-bottom: 20px; }
                    .code-box { background-color: #F4F7F4; border: 2px dashed #2D5A43; border-radius: 12px; padding: 18px; margin: 24px 0; }
                    .code { font-size: 36px; font-weight: 800; color: #2D5A43; letter-spacing: 8px; font-family: monospace; }
                    .expiration { font-size: 13px; color: #8C7872; margin-top: 8px; }
                    .footer { text-align: center; font-size: 12px; color: #A0AEC0; padding-top: 20px; border-top: 1px solid #F0EAE5; }
                  </style>
                </head>
                <body>
                  <div class="container">
                    <div class="header">
                      <div class="brand">florável</div>
                      <div class="subtitle">Cuidado & Acolhimento Materno</div>
                    </div>
                    <div class="content">
                      <div class="greeting">Olá, %s!</div>
                      <div class="message">
                        Recebemos uma solicitação para redefinir a senha da sua conta Florável. Utilize o código de uso único abaixo para criar sua nova senha:
                      </div>
                      <div class="code-box">
                        <div class="code">%s</div>
                        <div class="expiration">⏱️ Este código expira em 15 minutos e só pode ser utilizado uma vez.</div>
                      </div>
                      <div class="message" style="font-size: 13px; color: #718096;">
                        Se você não solicitou a redefinição de senha, ignore este e-mail. Sua senha atual permanecerá segura.
                      </div>
                    </div>
                    <div class="footer">
                      Florável © 2026 • Segurança e acolhimento em todos os momentos.
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(nomeExibicao, codigo != null ? HtmlUtils.htmlEscape(codigo) : "");
    }

    private String gerarTemplateBoasVindasHtml(String nome) {
        String nomeExibicao = escaparNome(nome, "Mãe");

        return """
                <!DOCTYPE html>
                <html lang="pt-BR">
                <head>
                  <meta charset="UTF-8">
                  <style>
                    body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #FAF7F5; margin: 0; padding: 24px; color: #2D3748; }
                    .container { max-width: 520px; margin: 0 auto; background-color: #ffffff; border-radius: 16px; padding: 36px; border: 1px solid #EAE3DE; box-shadow: 0 4px 12px rgba(0,0,0,0.03); }
                    .header { text-align: center; padding-bottom: 20px; border-bottom: 1px solid #F0EAE5; }
                    .brand { font-size: 28px; font-weight: bold; color: #2D5A43; letter-spacing: -0.5px; }
                    .subtitle { font-size: 13px; color: #7A8B7B; margin-top: 4px; }
                    .content { padding: 24px 0; text-align: center; }
                    .greeting { font-size: 20px; font-weight: 600; color: #2D5A43; margin-bottom: 12px; }
                    .message { font-size: 15px; line-height: 1.6; color: #4A5568; margin-bottom: 18px; }
                    .highlights { background-color: #F4F7F4; border-radius: 12px; padding: 18px 22px; text-align: left; font-size: 14px; color: #2D5A43; line-height: 1.7; margin: 20px 0; }
                    .footer { text-align: center; font-size: 12px; color: #A0AEC0; padding-top: 20px; border-top: 1px solid #F0EAE5; }
                  </style>
                </head>
                <body>
                  <div class="container">
                    <div class="header">
                      <div class="brand">florável</div>
                      <div class="subtitle">Cuidado & Acolhimento Materno</div>
                    </div>
                    <div class="content">
                      <div class="greeting">Bem-vinda à Florável, %s! 🌸</div>
                      <div class="message">
                        Seu e-mail foi confirmado com sucesso e seu espaço de acolhimento já está ativo.
                      </div>
                      <div class="highlights">
                        • Triagem emocional confidencial e personalizada<br/>
                        • Rodas de conversa e apoio com especialistas perinatais<br/>
                        • Sala de acolhimento segura para seus atendimentos
                      </div>
                      <div class="message" style="font-size: 13px; color: #718096;">
                        Conte com a Florável em cada fase da sua jornada.
                      </div>
                    </div>
                    <div class="footer">
                      Florável © 2026 • Apoio e acolhimento para mães em todos os momentos.
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(nomeExibicao);
    }
}
