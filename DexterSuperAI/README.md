# Dexter para Android

App nativo Android escrito em Kotlin e Jetpack Compose. Inclui chat com OpenAI, Gemini, Anthropic, OpenRouter e Ollama, comparação de modelos, histórico local, armazenamento criptografado de chaves, painel do aparelho e temas.

## Compilar e baixar

O GitHub Actions compila um APK de depuração quando há alterações no app Android. Veja **Actions > Build Android APK** neste repositório e baixe o artefato `dexter-debug-apk` de uma execução concluída.

Para compilar localmente, instale Android Studio estável, JDK 17 e Android SDK API 35; abra esta pasta (`DexterSuperAI`), sincronize o Gradle e escolha **Build > Build APK(s)**. O app requer Android 8.0 (API 26) ou superior.

## Configurar IA

Na tela **Multi-IA > Provedores**, escolha um provedor, informe sua chave de API e salve. O campo esconde a chave durante a digitação, e as chaves são criptografadas no aparelho. O histórico e as configurações de provedores ficam no armazenamento local do app. Chamadas remotas dependem de internet e da conta do provedor; podem ter cobrança própria. Ollama precisa de um servidor acessível no endereço configurado.

## Limitações

- O modelo local executado diretamente no aparelho ainda não está implementado.
- O servidor embarcado tem endpoints autenticados e escuta apenas em `127.0.0.1`; não é um servidor público.
