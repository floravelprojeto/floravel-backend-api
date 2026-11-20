/**
 * AWS Lambda — Notificador Orgânico Florável (Node.js 22.x, zero dependências externas)
 *
 * Suporta:
 * 1. Gatilhos agendados (Amazon EventBridge Scheduler) -> lembretes orgânicos / check-in carinhoso
 * 2. Gatilhos por fila (Amazon SQS) ou chamada HTTP (Function URL) -> confirmação de agendamento / convite RH
 *
 * Variáveis de ambiente obrigatórias na AWS Lambda:
 * - BREVO_API_KEY: chave da API REST do Brevo (v3)
 * - FROM_EMAIL: e-mail remetente verificado no Brevo (ex.: acolhimento@floravel.com.br)
 * - FROM_NAME: nome exibido (padrão: "Florável Acolhimento")
 */

const BREVO_ENDPOINT = "https://api.brevo.com/v3/smtp/email";

function buildEmailTemplate({ tipo = "LEMBRETE_SESSAO", nome = "Mãe", horario = "18:00", salaTitulo = "Roda de Acolhimento" }) {
  if (tipo === "CHECKIN_ORGANICO") {
    return {
      subject: "Florável • Como está o seu coração hoje?",
      htmlContent: `
        <div style="font-family: sans-serif; color: #2B2829; max-width: 560px; margin: auto; padding: 24px;">
          <h2 style="color: #294D33;">Olá, ${escapeHtml(nome)}</h2>
          <p>Passando só para lembrar que você não precisa dar conta de tudo sozinha.</p>
          <p>Se quiser fazer uma pausa de 2 minutinhos hoje, nosso Diário & Triagem Emocional e as Rodas de Conversa estão abertos para você.</p>
          <p style="margin-top: 24px; color: #516B55; font-size: 13px;">Com carinho,<br/>Equipe Florável</p>
        </div>
      `,
    };
  }

  return {
    subject: `Florável • Lembrete: ${salaTitulo} hoje às ${horario}`,
    htmlContent: `
      <div style="font-family: sans-serif; color: #2B2829; max-width: 560px; margin: auto; padding: 24px;">
        <h2 style="color: #294D33;">Olá, ${escapeHtml(nome)}</h2>
        <p>Sua sessão <strong>${escapeHtml(salaTitulo)}</strong> está chegando (horário: <strong>${escapeHtml(horario)}</strong>).</p>
        <p>Você pode entrar no portal Florável com alguns minutos de antecedência para testar seu áudio e câmera com tranquilidade.</p>
        <p style="margin-top: 24px; color: #516B55; font-size: 13px;">Com acolhimento,<br/>Equipe Florável</p>
      </div>
    `,
  };
}

function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

async function enviarEmailBrevo({ toEmail, toName, subject, htmlContent }) {
  const apiKey = process.env.BREVO_API_KEY;
  const fromEmail = process.env.FROM_EMAIL || "acolhimento@floravel.com.br";
  const fromName = process.env.FROM_NAME || "Florável Acolhimento";

  if (!apiKey) {
    throw new Error("Variável BREVO_API_KEY não configurada na Lambda.");
  }
  if (!toEmail) {
    throw new Error("Destinatário (toEmail) obrigatório.");
  }

  const response = await fetch(BREVO_ENDPOINT, {
    method: "POST",
    headers: {
      "accept": "application/json",
      "content-type": "application/json",
      "api-key": apiKey,
    },
    body: JSON.stringify({
      sender: { name: fromName, email: fromEmail },
      to: [{ email: toEmail, name: toName || toEmail }],
      subject,
      htmlContent,
    }),
  });

  if (!response.ok) {
    const errBody = await response.text();
    throw new Error(`Erro Brevo (${response.status}): ${errBody}`);
  }

  return response.json();
}

function extrairPayloads(event) {
  // 1. Amazon SQS batch
  if (Array.isArray(event?.Records)) {
    return event.Records.map((record) => {
      try {
        return JSON.parse(record.body || "{}");
      } catch {
        return {};
      }
    });
  }
  // 2. Function URL / API Gateway HTTP
  if (typeof event?.body === "string") {
    try {
      return [JSON.parse(event.body)];
    } catch {
      return [];
    }
  }
  // 3. Invocação direta ou EventBridge Scheduler
  return [event || {}];
}

export const handler = async (event) => {
  const payloads = extrairPayloads(event);
  const resultados = [];

  for (const item of payloads) {
    if (!item.email) {
      resultados.push({ status: "ignored", reason: "email ausente" });
      continue;
    }

    const template = buildEmailTemplate({
      tipo: item.tipo,
      nome: item.nome,
      horario: item.horario,
      salaTitulo: item.salaTitulo,
    });

    const resp = await enviarEmailBrevo({
      toEmail: item.email,
      toName: item.nome,
      subject: item.subject || template.subject,
      htmlContent: item.htmlContent || template.htmlContent,
    });

    resultados.push({ status: "sent", email: item.email, messageId: resp?.messageId || null });
  }

  return {
    statusCode: 200,
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ processados: resultados.length, resultados }),
  };
};
