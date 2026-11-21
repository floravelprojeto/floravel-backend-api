# ==============================================================================
# FLORÁVEL - AWS LAMBDA SERVERLESS EMAIL NOTIFICATION WORKER
# Nome da Função na AWS: floravel-enviar-email-notificacao
# Runtime: Python 3.12 (ou 3.11)
# ==============================================================================
import json
import os
import smtplib
from email.mime.multipart import MIMEMultipart
from email.mime.text import MIMEText

# Configurações obtidas das Variáveis de Ambiente da Lambda na AWS
SMTP_HOST = os.environ.get("SMTP_HOST", "smtp.gmail.com")
SMTP_PORT = int(os.environ.get("SMTP_PORT", 587))
SMTP_USER = os.environ.get("SMTP_USER", "")
SMTP_PASS = os.environ.get("SMTP_PASS", "")
REMETENTE = os.environ.get("REMETENTE", "acolhimento@floravel.com.br")

def lambda_handler(event, context):
    """
    Handler executado pela AWS Lambda quando recebe o evento do Spring Boot (EC2).
    O evento contém: destinatario, assunto, html, tipo, nome, codigo.
    """
    print(f"[FLORÁVEL LAMBDA] Evento recebido: {json.dumps(event, default=str)}")
    
    # Extrair payload do evento
    destinatario = event.get("destinatario")
    assunto = event.get("assunto", "🌸 Florável - Notificação de Conta")
    html_content = event.get("html", "")
    tipo = event.get("tipo", "NOTIFICACAO")
    
    if not destinatario or not html_content:
        return {
            "statusCode": 400,
            "body": json.dumps({"erro": "Destinatário ou conteúdo HTML ausente."})
        }
        
    # Se credenciais de envio real não estiverem configuradas, simular com sucesso (Mock para Demo)
    if not SMTP_USER or not SMTP_PASS:
        print(f"[FLORÁVEL LAMBDA SIMULAÇÃO] Enviado com sucesso para {destinatario} | Tipo: {tipo}")
        return {
            "statusCode": 200,
            "body": json.dumps({
                "status": "SIMULADO_SUCESSO",
                "destinatario": destinatario,
                "tipo": tipo
            })
        }
        
    try:
        # Criar mensagem MIME Multipart
        msg = MIMEMultipart("alternative")
        msg["Subject"] = assunto
        msg["From"] = f"Florável - Acolhimento Materno <{REMETENTE}>"
        msg["To"] = destinatario
        
        # Anexar corpo HTML
        part_html = MIMEText(html_content, "html", "utf-8")
        msg.attach(part_html)
        
        # Enviar via SMTP com TLS
        with smtplib.SMTP(SMTP_HOST, SMTP_PORT, timeout=10) as server:
            server.starttls()
            server.login(SMTP_USER, SMTP_PASS)
            server.sendmail(REMETENTE, [destinatario], msg.as_string())
            
        print(f"[FLORÁVEL LAMBDA] E-mail enviado com sucesso via SMTP para {destinatario}")
        return {
            "statusCode": 200,
            "body": json.dumps({
                "status": "ENVIADO_COM_SUCESSO",
                "destinatario": destinatario
            })
        }
    except Exception as e:
        print(f"[FLORÁVEL LAMBDA ERRO] Falha ao enviar e-mail: {str(e)}")
        return {
            "statusCode": 500,
            "body": json.dumps({"erro": str(e)})
        }
