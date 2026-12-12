# Dexter

O Dexter é um assistente de IA com duas interfaces no mesmo repositório:

- **App Android nativo:** projeto Kotlin/Jetpack Compose em [`DexterSuperAI`](DexterSuperAI/README.md), com chat multi provedores, histórico local, cofre criptografado para chaves, painel do aparelho e servidor local opcional.
- **App web:** interface de chat responsiva servida por Node.js na raiz deste repositório.

## App web

Requer Node.js 18+ e uma chave de API da OpenAI. Copie `.env.example` para `.env`, configure `OPENAI_API_KEY` e inicie:

```sh
cp .env.example .env
npm start
```

Abra `http://localhost:3000`. A chave fica no servidor; não envie `.env` ao GitHub. O uso da API pode ter custo separado.

## App Android

Abra a pasta `DexterSuperAI` no Android Studio e sincronize o projeto Gradle. Para usar provedores remotos, cadastre a chave correspondente na aba **Provedores**. O app guarda as chaves no armazenamento criptografado do Android. Confira as instruções e limitações em [`DexterSuperAI/README.md`](DexterSuperAI/README.md).
