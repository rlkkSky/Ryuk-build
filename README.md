# Ryuk v1 (Android)

Base inspirada no conceito do [OpenCode Mobile](https://github.com/anomalyco/opencode-mobile) (MIT). Este é um projeto novo "Ryuk" com UI escura e menu de configurações.

## Modos
- **Minha IA (iniciante, ensinável):** começa simples. Você ensina regras e memória nas Configurações (ou comandos `aprenda: ...` / `regra: ...`). Se você configurar uma API, ela usa a API respeitando suas regras/memória.
- **API direta (standalone):** chama uma API compatível com OpenAI (`/v1/chat/completions`) usando sua Base URL + chave + modelo.
- **Servidor OpenCode (cliente):** envia mensagens para um servidor OpenCode configurado por URL.

## Nuvem
- Configuração de endpoint + token para sincronizar (JSON) suas regras/memória/config sem ocupar espaço no celular. Você controla a conta/endpoint.

## Build (recomendado: GitHub Actions)
O workflow `.github/workflows/build-apk.yml` gera o APK (artifact `ryuk-v1-debug-apk`).

## Build local (PC)
```bash
./gradlew :app:assembleDebug
```
Requer JDK 17 e Android SDK (platform 34).

## Build no celular (AndroidIDE / Android Code Studio)
1. Copie este projeto para o celular (zip do código-fonte).
2. Extraia e abra a pasta no AndroidIDE/Android Code Studio (ele detecta o `build.gradle`).
3. Instale os build tools quando pedir e rode o build.
Obs.: projeto Gradle no celular é lento e pode falhar por memória.

## Nota
O APK pronto precisa ser compilado pelo toolchain Android (Gradle/AGP). Este ambiente não tinha Android SDK instalado, então o código-fonte e o workflow de build foram entregues prontos.
