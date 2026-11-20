# AWS Lambda — Notificador Orgânico Florável

Função Serverless em **Node.js 22.x** (zero dependências externas) para enviar lembretes de sessões e mensagens de cuidado orgânicas via **Brevo REST API**.

## Passo a passo no Console da AWS (5 minutos)

1. Acesse **AWS Lambda → Create function → Author from scratch**:
   - **Function name:** `floravel-notificador-organico`
   - **Runtime:** `Node.js 22.x`
2. Cole o conteúdo de `index.mjs` no editor de código da Lambda e clique em **Deploy**.
3. Vá em **Configuration → Environment variables → Edit** e adicione:
   - `BREVO_API_KEY`: sua API Key v3 do Brevo (gerada em *SMTP & API → API Keys* no painel Brevo)
   - `FROM_EMAIL`: seu e-mail remetente verificado no Brevo
   - `FROM_NAME`: `Florável Acolhimento`
4. **(Opcional — Disparo Orgânico Agendado):**
   - Em **Add trigger**, selecione **EventBridge (CloudWatch Events)** → *Create a new rule* → **Schedule expression**: `cron(0 12 * * ? *)` (dispara todo dia às 09h de Brasília).
5. **Teste rápido na aba Test:**
   ```json
   {
     "tipo": "LEMBRETE_SESSAO",
     "nome": "Mariana Silva",
     "email": "seu-email-de-teste@exemplo.com",
     "salaTitulo": "Roda de Acolhimento: Os Primeiros Meses",
     "horario": "18:00"
   }
   ```
