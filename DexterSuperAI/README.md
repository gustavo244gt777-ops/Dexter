# Dexter para Android

App nativo Android escrito em Kotlin e Jetpack Compose. Inclui chat com OpenAI, Gemini, Anthropic, OpenRouter e Ollama, comparação de modelos, histórico Room, armazenamento criptografado de chaves, painel de telemetria e temas.

## Abrir e compilar

1. Instale o Android Studio estável e os componentes Android SDK para API 35.
2. Abra esta pasta (`DexterSuperAI`) no Android Studio.
3. Aguarde a sincronização Gradle e escolha **Build > Build APK(s)**.
4. Instale no Android 8.0 (API 26) ou superior, ou execute pelo Android Studio em um dispositivo/emulador.

O projeto requer JDK 17. O servidor local opcional usa `127.0.0.1:8448` e só aceita requisições com token temporário.

## Configurar IA

Na tela **Multi-IA > Provedores**, escolha um provedor, informe sua chave de API e salve. O campo oculta a chave durante a digitação. Chaves são criptografadas no aparelho; elas não fazem parte do projeto nem devem ser adicionadas ao GitHub. Chamadas remotas dependem de internet e da conta do respectivo provedor; podem ter cobrança própria. Ollama só funciona se houver um servidor Ollama acessível no endereço configurado.

## Limitações conhecidas

- O projeto ainda precisa ser sincronizado e compilado no Android Studio para validar todas as dependências e gerar um APK.
- O motor de modelo local no próprio aparelho ainda não está implementado. O provedor Ollama é um endpoint externo/local de rede.
- O servidor embarcado oferece endpoints autenticados de saúde, telemetria e chat; não é um servidor público e escuta somente em `127.0.0.1`.
