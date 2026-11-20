package br.com.floravel.floravel.modules.auth.service;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailServiceTest {

    @Test
    @DisplayName("Deve executar fallback de desenvolvimento sem exceções quando JavaMailSender for null")
    void deveExecutarFallbackQuandoMailSenderForNull() {
        EmailService emailService = new EmailService();
        ReflectionTestUtils.setField(emailService, "remetente", "nao-responda@floravel.com.br");

        assertDoesNotThrow(() -> {
            emailService.enviarCodigoConfirmacao("mae@floravel.com", "Maria", "123456");
            emailService.enviarCodigoRecuperacaoSenha("mae@floravel.com", "Maria", "654321");
            emailService.enviarEmailBoasVindas("mae@floravel.com", "Maria");
        });
    }

    @Test
    @DisplayName("Deve enviar HTML com nome escapado quando JavaMailSender estiver configurado")
    void deveEnviarHtmlComNomeEscapadoQuandoMailSenderConfigurado() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        MimeMessage mimeRecuperacao = new MimeMessage(Session.getInstance(new Properties()));
        MimeMessage mimeBoasVindas = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeRecuperacao, mimeBoasVindas);

        EmailService emailService = new EmailService();
        ReflectionTestUtils.setField(emailService, "mailSender", mailSender);
        ReflectionTestUtils.setField(emailService, "remetente", "acolhimento@floravel.com.br");

        emailService.enviarCodigoRecuperacaoSenha("ana@floravel.com", "Ana <script>alert(1)</script>", "789012");
        emailService.enviarEmailBoasVindas("ana@floravel.com", "Ana <b>Silva</b>");

        verify(mailSender, times(2)).send(any(MimeMessage.class));
        assertEquals("🔐 Florável - Código para redefinição de senha", mimeRecuperacao.getSubject());
        assertEquals("🌸 Bem-vinda à Florável! Seu cadastro foi confirmado", mimeBoasVindas.getSubject());

        String rawContent = extractText(mimeRecuperacao);
        assertFalse(rawContent.contains("<script>"));
        assertTrue(rawContent.contains("&lt;script&gt;"));
        assertTrue(rawContent.contains("789012"));
    }

    @Test
    @DisplayName("Deve absorver falha SMTP sem propagar exceção para o chamador")
    void deveAbsorverFalhaSmtpSemPropagarExcecao() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        MimeMessage mime = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mime);
        doThrow(new MailSendException("SMTP offline")).when(mailSender).send(any(MimeMessage.class));

        EmailService emailService = new EmailService();
        ReflectionTestUtils.setField(emailService, "mailSender", mailSender);
        ReflectionTestUtils.setField(emailService, "remetente", "acolhimento@floravel.com.br");

        assertDoesNotThrow(() -> {
            emailService.enviarCodigoRecuperacaoSenha("ana@floravel.com", "Ana", "112233");
            emailService.enviarEmailBoasVindas("ana@floravel.com", "Ana");
        });
    }

    @Test
    @DisplayName("Deve tratar destinatário, nome e código nulos sem lançar exceção")
    void deveTratarCamposNulosSemLancarExcecao() {
        EmailService serviceSemMailSender = new EmailService();
        ReflectionTestUtils.setField(serviceSemMailSender, "remetente", "nao-responda@floravel.com.br");

        assertDoesNotThrow(() -> {
            serviceSemMailSender.enviarCodigoConfirmacao(null, null, null);
            serviceSemMailSender.enviarCodigoRecuperacaoSenha(null, null, null);
            serviceSemMailSender.enviarEmailBoasVindas(null, null);
        });

        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailService serviceComMailSender = new EmailService();
        ReflectionTestUtils.setField(serviceComMailSender, "mailSender", mailSender);
        ReflectionTestUtils.setField(serviceComMailSender, "remetente", "acolhimento@floravel.com.br");

        assertDoesNotThrow(() -> {
            serviceComMailSender.enviarCodigoConfirmacao(null, null, null);
            serviceComMailSender.enviarCodigoRecuperacaoSenha(null, null, null);
            serviceComMailSender.enviarEmailBoasVindas(null, null);
            serviceComMailSender.enviarCodigoConfirmacao("   ", "Ana", null);
        });
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    private String extractText(jakarta.mail.Part part) throws Exception {
        Object content = part.getContent();
        if (content instanceof String str) {
            return str;
        }
        if (content instanceof jakarta.mail.Multipart multipart) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                sb.append(extractText(multipart.getBodyPart(i)));
            }
            return sb.toString();
        }
        return "";
    }
}
