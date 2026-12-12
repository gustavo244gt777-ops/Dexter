# Dexter

Dexter é um assistente de IA em português, com interface responsiva para celular e computador. As conversas ficam salvas no navegador e a chave de API permanece no servidor.

## Requisitos

- Node.js 18 ou superior
- Uma chave de API da OpenAI com acesso à API (o uso da API pode ter cobrança separada da assinatura do ChatGPT)

## Rodar localmente

```sh
git clone https://github.com/gustavo244gt777-ops/Dexter.git
cd Dexter
cp .env.example .env
```

Edite `.env` e coloque sua chave em `OPENAI_API_KEY`. Depois rode `npm start` e abra `http://localhost:3000`. No Termux, instale Node.js com `pkg install nodejs` antes de executar.

## Configuração

- `OPENAI_API_KEY`: chave da API, mantida somente no servidor.
- `OPENAI_MODEL`: modelo a usar (padrão: `gpt-4.1-mini`).
- `PORT`: porta local (padrão: `3000`).

Não publique o arquivo `.env` nem compartilhe sua chave. O histórico é guardado no `localStorage` do navegador; as mensagens são enviadas ao provedor de IA para gerar respostas.
