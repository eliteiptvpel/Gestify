# Gestify — Gestor de Clientes

Aplicativo Android nativo, **100% offline**, para controlar clientes, mensalidades, vencimentos e cobranças pelo WhatsApp.

![Prévia do app](docs/preview.png)

## Funcionalidades

- Cadastro de clientes com nome, WhatsApp, valor, plano, vencimento e observações
- Status **Ativo/Vencido** automático pela data, com opção de ajuste manual
- Planos **mensal, bimestral, trimestral, semestral, anual ou personalizado**
- Painel com total a receber e valor em atraso
- Busca por nome/WhatsApp e filtros por status
- **Registro de pagamento** com desconto, histórico e avanço automático do vencimento
- Tela de detalhes do cliente com histórico completo
- **Relatório mensal de recebimentos**
- Mensagens de WhatsApp personalizadas e editáveis
- **Envio em massa**: selecione clientes manualmente e abra uma conversa por vez com a mensagem pronta
- Importação de contato da agenda do celular
- Lembretes locais de vencimento
- Tema claro, escuro ou do sistema
- Dados salvos somente no aparelho (SQLite), sem servidor e sem permissão de internet

## Como instalar

1. Abra **[Releases](https://github.com/eliteiptvpel/Gestify/releases/latest)**.
2. Baixe o APK mais recente.
3. No Android, permita a instalação de apps desconhecidos para o navegador/gerenciador de arquivos.
4. Instale o APK. Requer Android 8.0 ou superior.

Se já existir uma versão anterior instalada, basta instalar o novo APK por cima. A assinatura é a mesma e os dados são preservados.

## Atualizações

Cada alteração publicada gera uma **nova release assinada** em [Releases](https://github.com/eliteiptvpel/Gestify/releases). Para atualizar no celular:

- baixe a release mais recente e instale por cima da versão atual; ou
- use o **[Obtainium](https://github.com/ImranR98/Obtainium)** apontando para este repositório para baixar as atualizações automaticamente.

O APK é assinado sempre com a mesma keystore, então as atualizações mantêm os dados do aparelho.

### Publicar uma nova versão

Autentique-se uma vez no GitHub (o Git Credential Manager guarda a credencial com segurança):

```bash
git push origin main
```

Depois, para cada alteração, execute:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\publicar.ps1 -Mensagem "descrição da alteração"
```

O script compila o APK de release assinado, envia o código para o GitHub e publica a release com o APK. Ele usa a credencial segura do Windows; alternativamente, respeita a variável `GITHUB_TOKEN` se ela tiver permissão de escrita.

O `versionCode` é gerado automaticamente e cresce a cada publicação, garantindo que o Android aceite a atualização.

## Estrutura

```
android/               App Android nativo (Kotlin + Jetpack Compose)
prototipo/             Protótipo visual navegável (HTML) usado na aprovação do design
scripts/publicar.ps1   Build + push + release automática no GitHub
docs/preview.png       Imagem de prévia
```

## Build local

Pré-requisitos: JDK 17+ e Android SDK com API 35 e build-tools 35.

```bash
cd android
./gradlew :app:assembleRelease
```

O APK é gerado em `android/app/build/outputs/apk/release/app-release.apk`.

Para compilar localmente é necessário ter a keystore em `android/app/gestor-clientes.jks`. Ela **não é versionada** por segurança. As senhas padrão de desenvolvimento ficam em `android/app/build.gradle.kts` e podem ser sobrescritas pelas variáveis `KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD`.

## Assinatura e segurança

- A keystore fica somente na máquina local (`android/app/gestor-clientes.jks`) e está no `.gitignore`.
- **Nunca envie a keystore para este repositório público.** Sem ela não é possível publicar atualizações que instalem por cima da versão existente.
- Faça backup da keystore e das senhas em local seguro.

## Privacidade

- Todos os dados ficam em um banco SQLite no próprio aparelho.
- O app não possui permissão de internet nem backend.
- O WhatsApp é aberto por um intent externo com a mensagem pronta; o envio é confirmado por você.
- Desinstalar o app remove os dados locais.

## Limitações

- O WhatsApp não permite envio totalmente automático em massa. O app prepara e abre uma conversa por vez; você toca em enviar e avança para o próximo cliente.
- Os lembretes usam o WorkManager e podem sofrer pequenos atrasos pelo gerenciamento de bateria do Android.

## Tecnologias

Kotlin, Jetpack Compose, Material 3, SQLite (SQLiteOpenHelper), WorkManager, AndroidX Activity Result e APIs nativas de intents.
