# Gestify — Gestor de Clientes

Aplicativo Android nativo, **100% offline**, para controlar clientes, mensalidades, vencimentos e cobranças pelo WhatsApp.

![Gestify — sua gestão mais simples](docs/gestify-banner.png)

## Funcionalidades

- Cadastro de clientes com nome, WhatsApp, valor, vencimento e observações; o vencimento de um novo cliente já vem preenchido com o **dia atual** e pode ser alterado pelo calendário; observações aparecem na linha do cliente na tela inicial
- **Painel do cliente**: Spark, Supercine, Fast, Upplay ou personalizado
- **Pontos do cliente**: quantidade personalizada, exibida no cartão e nos detalhes
- Status **Ativo/Vencido** automático pela data, com opção de ajuste manual
- Painel com **total a receber hoje** (soma dos vencimentos do dia) e valor em atraso
- **Botão Hoje** entre Ativos e Vencidos, com filtro rápido para os vencimentos do dia
- Indicadores **Ativos**, **Hoje** e **Vencidos** clicáveis para filtrar a lista
- Busca por nome/WhatsApp **sem diferenciar acentos, maiúsculas/minúsculas, espaços ou pontuação**, por qualquer parte do nome, palavras em qualquer ordem e telefone; filtros por status e ordenação por **Vencimento** (padrão), **Nome** ou **Painel**
- **Lista paginada**: 10 clientes por página por padrão, com botões **Anterior/Próxima** e escolha de **10, 15, 20, 30 ou todos** por página; a escolha fica salva
- O filtro selecionado (**Ativos**, **Hoje** ou **Vencidos**) permanece ativo ao abrir um cliente e voltar para a tela inicial
- **Registro de pagamento** com **valor recebido editável**, **meses de renovação** e avanço automático do vencimento; cliente **vencido** conta a partir da **data do pagamento** e cliente **em dia** conta a partir do **vencimento atual**; ao concluir, mostra **“Renovado com sucesso”** e volta para a tela inicial
- **Aviso de cliente duplicado** ao cadastrar: verifica **nome** (ignorando maiúsculas, acentos e espaços extras) e **telefone** normalizado, e pergunta se deseja adicionar mesmo assim
- **Notas de atualização** exibidas no app após instalar uma nova versão, com a lista do que foi adicionado ou modificado
- Tela de detalhes do cliente com histórico completo
- **Relatório diário (primeira aba)**: recebido no dia, despesas do dia, líquido do dia, lista de pagamentos/despesas e **saldo de créditos por painel editável**
- **Relatório mensal em página própria**: total a receber no mês, recebido até hoje, em atraso, **despesas do mês (custos de recargas + custo dos créditos)**, líquido atual, possível líquido do mês e resumo de créditos adquiridos/consumidos
- **Tabelas de receita bruta/líquida a receber e já recebida**, com previsão de despesa em créditos e gastos do mês até hoje
- **Relatório anual** com possível no ano, líquido até a data atual, **despesas do ano (custos de recargas + custo dos créditos)** e resumo de créditos do ano
- **Comparação entre dois meses** com os principais valores
- **Custos de recargas** lançáveis por mês, com **painel** (Spark, Supercine, Fast, Upplay ou personalizado) e **quantidade de créditos adquiridos**
- **Saldo de créditos por painel**: recargas somam créditos, cada renovação consome os créditos do cliente **multiplicados pelos meses renovados**; o botão **+** ao lado de cada painel adiciona créditos aos adquiridos, e o lápis edita apenas **saldo atual, custo por 1 crédito e endereço (URL)**
- **Endereço (URL) por painel**, editável junto do custo, e botão **+** em Créditos por painel para cadastrar novos painéis; na tela inicial, o nome do painel abre o site no navegador padrão do aparelho
- **Custo por 1 crédito** configurável por painel: o valor é multiplicado pelos créditos usados nas renovações e entra como despesa no Diário, Mensal e Anual
- **Soma dos saldos por painel** exibida nos relatórios Mensal e Anual; em **Despesas do mês** o ícone de gráfico e o valor ficam em vermelho
- O cálculo de créditos usa **créditos do cliente × meses de renovação × custo do crédito**; os pontos são exibidos separadamente e não entram no custo
- **Consumos de créditos editáveis no Diário** para corrigir lançamentos antigos
- **Ganhos extras** lançáveis no Diário: todo valor adicionado soma na receita do dia, do mês e do ano
- **Valor bruto e líquido separados** nos relatórios: o bruto mostra a receita antes do custo dos créditos e o líquido já com todos os descontos
- **Edições e confirmações em janelas internas do app**, sem usar janelas do sistema
- **Custo de crédito por mês** no cadastro do cliente, com prévia do saldo do painel antes e depois da renovação
- Mensagens de WhatsApp personalizadas e editáveis
- **Envio em massa** e **exclusão em lote** com confirmação: selecione clientes manualmente para abrir conversas ou excluir
- **Importação de contato da agenda** com o número completo (+55) e edição em qualquer posição do telefone
- **Notificação diária** com a quantidade de vencimentos do dia, com **horários e quantidade de vezes personalizáveis** (até 8 por dia), **som próprio do app**, **diagnóstico de permissões nos Ajustes**, botão **Reagendar notificações** e opção de ativar/desativar
- **Verificar atualizações** nos Ajustes: consulta a versão mais recente no GitHub, baixa o APK pelo próprio app e abre a instalação
- **Busca automática de atualização ao abrir o app**: se houver versão nova, avisa, baixa e permite instalar sem abrir o navegador
- Tema claro, escuro ou do sistema
- Dados salvos somente no aparelho (SQLite), sem servidor; a internet é usada apenas para verificar atualizações

> **Versão 1.0.0:** a instalação começa com **todos os dados e relatórios zerados**. Ao atualizar de uma versão anterior, os dados antigos são apagados uma única vez.

## Como instalar

1. Abra **[Releases](https://github.com/eliteiptvpel/Gestify/releases/latest)**.
2. Baixe o APK mais recente (ex.: `Gestify.1.2.6.apk`).
3. No Android, permita a instalação de apps desconhecidos para o navegador/gerenciador de arquivos.
4. Instale o APK. Requer Android 8.0 ou superior.

Se já existir uma versão anterior instalada, basta instalar o novo APK por cima. A assinatura é a mesma e os dados são preservados.

## Versões e atualizações

- A versão começa em **0.0.1** e sobe o patch a cada publicação: `0.0.2`, `0.0.3`...
- O arquivo publicado segue o padrão **`Gestify 0.0.x.apk`**.
- O `versionCode` interno é sempre crescente, então o Android aceita a atualização por cima.
- Cada nova release é assinada com a mesma keystore e mantém os dados do aparelho.
- Ao publicar uma versão, adicione a versão e a lista de mudanças em `Novidades.kt`; o app mostra as notas automaticamente na primeira abertura após a atualização.
- **A partir da 1.0.0, todas as atualizações preservam os dados**: clientes, pagamentos, custos e créditos. A limpeza ocorreu somente na migração para a 1.0.0; versões posteriores apenas aplicam as alterações solicitadas.

Para atualizar no celular:

- baixe a release mais recente e instale por cima; ou
- use o **[Obtainium](https://github.com/ImranR98/Obtainium)** apontando para este repositório para baixar as atualizações automaticamente.

### Publicar uma nova versão

Autentique-se uma vez no GitHub (o Git Credential Manager guarda a credencial com segurança):

```bash
git push origin main
```

Depois, para cada alteração, execute:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\publicar.ps1 -Mensagem "descrição da alteração"
```

O script lê o `version.txt`, incrementa a versão, compila o APK de release assinado, envia o código e publica a release.

## Estrutura

```
android/               App Android nativo (Kotlin + Jetpack Compose)
prototipo/             Protótipo visual navegável usado na aprovação do design
scripts/publicar.ps1   Build + push + release automática no GitHub
version.txt            Versão atual do app (incrementada pelo publicador)
docs/                  Ícone, banner e imagens do projeto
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
- O app não possui backend nem envia dados de clientes. A permissão de internet é usada somente para verificar e baixar atualizações; a permissão de instalação é usada para aplicar o APK baixado.
- O WhatsApp é aberto por um intent externo com a mensagem pronta; o envio é confirmado por você.
- Desinstalar o app remove os dados locais.

## Limitações

- O WhatsApp não permite envio totalmente automático em massa. O app prepara e abre uma conversa por vez; você toca em enviar e avança para o próximo cliente.
- A verificação de atualizações precisa de conexão com a internet; o restante do app funciona offline.
- A notificação diária usa **alarmes exatos do Android** nos horários personalizados nos Ajustes (até 8 vezes por dia) e é reagendada ao abrir o app, reiniciar o aparelho ou atualizar. Em **Ajustes → Diagnóstico das notificações** é possível verificar e liberar permissão de notificações, canal, alarmes exatos e otimização de bateria.

## Tecnologias

Kotlin, Jetpack Compose, Material 3, SQLite (SQLiteOpenHelper), AlarmManager, AndroidX Activity Result e APIs nativas de intents.
