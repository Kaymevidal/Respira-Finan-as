# Respira Finanças

App Android para organizar o dinheiro do dia a dia: contas e carteiras, gastos, contas fixas com lembrete de vencimento, compras parceladas e um assistente no chat que entende **voz** e texto em português, ajuda a decidir compras e lembra da sua vida financeira.

Tudo roda **no aparelho**: sem conta, sem servidor e sem API de IA.

> ⚠️ **O Respira ainda está em desenvolvimento.** Ele não tem login, backup automático nem sincronização.
> Antes de guardar informações financeiras importantes, leia [Limitações atuais e cuidados importantes](#limitações-atuais-e-cuidados-importantes).

## Download

**[⬇ Baixar Respira v1.0.1 (APK, 116 KB)](https://github.com/Kaymevidal/Respira-Finan-as/raw/main/release/Respira-v1.0.1.apk)**

SHA-256 do APK: `13b64e5329cf234667826f0d26d08d38ffcbdc042a8db357fb743fecad1caf4b`

Requer Android 8.0 ou mais recente. Para instalar:

1. Baixe o APK pelo celular.
2. Abra o arquivo e permita "instalar apps desconhecidos" para o navegador ou gerenciador de arquivos, se o Android pedir.
3. Na primeira abertura, o app pergunta seu nome, saldo atual, renda e dia do pagamento (tudo opcional).

> **Vindo da v1.0.0? Faça um backup antes.** A v1.0.0 foi assinada com uma chave de desenvolvimento e a v1.0.1 com a chave definitiva do projeto, por isso o Android **não instala a v1.0.1 por cima**. Faça assim, uma única vez:
> 1. Na versão atual, use **Ajustes › Fazer backup** e guarde o arquivo.
> 2. Desinstale o Respira (isso apaga os dados do celular, por isso o backup).
> 3. Instale a v1.0.1.
> 4. Use **Ajustes › Restaurar backup** e escolha o arquivo.
>
> Da v1.0.1 em diante, as novas versões instalam por cima normalmente.
>
> O APK não vem da Play Store, então o Play Protect pode mostrar um aviso de "app não verificado". O certificado de assinatura do Respira tem SHA-256 `6d96c87112a6a24fd78b98c6e5b6a9e4fa29dae9ee64236fb2b3332b54988bd6`.

## Telas

As imagens abaixo foram capturadas do app rodando num Android 15, com dados de exemplo.

| Início | Novo lançamento | Contas fixas | Dívidas e parcelas |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/inicio.png" width="200"> | <img src="docs/screenshots/lancamento.png" width="200"> | <img src="docs/screenshots/contas-fixas.png" width="200"> | <img src="docs/screenshots/dividas.png" width="200"> |

| Chat: lançar falando | Chat: vale a pena parcelar? | Chat: quanto posso gastar | Para onde foi |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/chat-lancamento.png" width="200"> | <img src="docs/screenshots/chat-parcelamento.png" width="200"> | <img src="docs/screenshots/chat-quanto-posso.png" width="200"> | <img src="docs/screenshots/para-onde-foi.png" width="200"> |

| Memória do assistente | Ajustes | Lembrete de vencimento |
|:---:|:---:|:---:|
| <img src="docs/screenshots/memoria.png" width="200"> | <img src="docs/screenshots/ajustes.png" width="200"> | <img src="docs/screenshots/lembrete.png" width="200"> |

## Funcionalidades

### Dinheiro
- **Saldo geral e "disponível depois das contas"**: mostra o saldo de todas as contas e quanto sobra depois de pagar tudo o que vence até o próximo pagamento (ou o fim do mês, se o dia do pagamento não estiver definido).
- **Contas e carteiras**: banco, carteira, poupança e investimento, cada uma com saldo próprio. A opção "Ajustar saldo" lança a diferença quando o app não bate com o banco.
- **Lançamentos**: entrada ou saída, com valor, descrição, categoria, conta e data. Um lançamento pode virar **conta fixa**, que se repete todo mês.
- **Extrato**: agrupado por dia, com filtros (tudo, entradas, saídas, fixas, diárias) e navegação por mês. Tocar num item abre a edição.
- **Contas fixas e vencimentos**: aluguel, luz, internet e assinaturas, mostrando o próximo vencimento, as atrasadas e as já pagas no mês, com o botão "marcar como paga".
- **Dívidas e parcelas**: compras parceladas com progresso (ex.: 4/10 pagas), próxima parcela, total que falta e quanto da renda vai para parcelas.
- **Para onde foi**: resumo do mês com entradas, saídas, resultado, gastos por categoria, comparação com o mês anterior e uma dica.
- **Lembretes de vencimento**: notificação diária às 9h com as contas e parcelas que vencem nos próximos dias (antecedência configurável) e as atrasadas.
- **Backup manual e exportação**: exporta CSV (abre no Excel ou Planilhas) e salva ou restaura **manualmente** um arquivo com o banco inteiro. Não existe backup automático. O app lembra de fazer backup se o último tiver mais de 30 dias.

### Assistente no chat
- **Fale ou escreva**: o botão de microfone usa o reconhecimento de voz do próprio Android, em português.
- **Lança por você, com confirmação**: "gastei 86,40 no mercado São Judas" vira um cartão com valor, descrição, categoria, conta e data. **Nada é salvo sem tocar em Confirmar** (dá para desligar em Ajustes).
- **Entende vários tipos de pedido**:
  - gastos e entradas: "recebi 1500 do freela", "paguei 50 de uber ontem no nubank"
  - contas fixas: "conta fixa internet 99,90 vence dia 10" (se faltar o dia, ele pergunta)
  - pagamentos: "paguei a luz", "paguei a parcela da geladeira"
  - compras parceladas: "comprei uma geladeira de 3000 em 10x"
  - valores por extenso, como os que vêm da voz: "dois mil e quinhentos", "cinquenta reais"
- **Ajuda a decidir compras**: em "vale a pena parcelar um celular de 2400 em 12x com juros de 2%?", ele calcula a parcela (tabela Price), quanto você pagaria de juros e quanto sobra no seu mês. Diz se cabe com folga, se aperta ou se não cabe, sugere o número mínimo de parcelas e compara com juntar dinheiro e comprar à vista. Sem o número de parcelas, ele mostra as opções de 3×, 6×, 10× e 12×.
- **Responde perguntas**: "quanto posso gastar hoje?", "o que vence?", "quanto gastei com mercado este mês?", "resumo do mês", "minhas dívidas", "saldo".
- **Dicas para poupar** a partir dos seus números: categoria que passou da média, assinaturas somadas no ano, peso das parcelas na renda, gastos pequenos que escapam, reserva de emergência e progresso da meta.
- **Memória da sua vida financeira**:
  - o que você conta: nome, renda, dia do pagamento, metas ("minha meta é juntar 5000 até junho") e anotações ("lembre que o IPVA vence em janeiro")
  - o que ele aprende com os lançamentos: renda média, gastos fixos, parcelas, gastos do dia a dia e sobra mensal

  Tudo isso aparece e pode ser editado em **Ajustes › Memória do assistente**.

## Decisões de stack

| Decisão | Por quê |
|---|---|
| **Java + Android SDK puro, sem bibliotecas** (sem AndroidX, sem Compose) | O APK fica com ~116 KB, compila em segundos e não depende de versões de bibliotecas de terceiros. O app é simples o bastante para não precisar delas. |
| **Interface montada em código** (sem layouts XML) | Um pequeno kit (`Ui.java`) reproduz o protótipo (cores, cantos, chips e tipografia) num só lugar, e todas as telas usam os mesmos componentes. |
| **SQLite nativo** (`SQLiteOpenHelper`) | Banco relacional local, sem ORM: contas, lançamentos, contas fixas, compras parceladas, memória, anotações e conversa. Valores guardados em **centavos (`long`)** para evitar erros de arredondamento. |
| **Assistente por regras, local** (`Assistant.java`) | Pedido do projeto: **sem API**. O assistente normaliza o texto, converte números por extenso, identifica valores, parcelas, dias e juros, extrai a descrição e decide a intenção. Assim funciona offline, é instantâneo e não tem custo. O app não tem permissão de internet. |
| **Memória = os próprios dados** | Em vez de um modelo, a "memória" é o histórico do banco mais fatos guardados (renda, metas, anotações). Cálculos como sobra mensal e médias de 3 meses ficam em `Finance.java`. |
| **Voz pelo `RecognizerIntent` do Android** | Usa o serviço de reconhecimento de fala do aparelho (pt-BR), sem chave nem SDK extra. Esse serviço é de terceiros (normalmente o Google) e pode enviar o áudio para a internet; o app avisa isso no primeiro uso do microfone. |
| **Lembretes com `AlarmManager`** | Um alarme diário às 9h, reagendado quando o celular reinicia (`BOOT_COMPLETED`). Não precisa de permissão de alarme exato. |
| **Backup e CSV via Storage Access Framework** | O usuário escolhe onde salvar (Drive, Downloads etc.) sem permissão de armazenamento. |
| **minSdk 26 / targetSdk 35** | Android 8+ permite usar `java.time` sem desugaring. O app trata o modo tela cheia (edge-to-edge) do Android 15. |

## Estrutura

```
app/src/main/java/com/respira/financas/
├── MainActivity.java     navegação, voz, backup/CSV
├── Assistant.java        assistente: entende frases, propõe lançamentos, analisa parcelamentos
├── Finance.java          cálculos: disponível, vencimentos, médias, dicas, metas
├── Db.java               SQLite (contas, lançamentos, contas fixas, parcelas, memória, chat)
├── Money.java            centavos ⇄ "R$ 1.234,56", datas em português
├── Ui.java / Form.java   componentes visuais e formulários
├── Reminders.java        notificações de vencimento (+ ReminderReceiver)
└── *Page.java            telas: Home, Chat, TxEditor, Bills, Debts, Summary,
                          Statement, Accounts, Memory, Settings
```

## Compilar

Requisitos: JDK 17+ e Android SDK (platform 35, build-tools 35).

```bash
echo "sdk.dir=/caminho/para/Android/Sdk" > local.properties
./gradlew testDebugUnitTest   # testes de valores, datas e interpretação de frases
./gradlew assembleRelease
# APK em app/build/outputs/apk/release/
```

**Assinatura de release.** O APK de release é assinado com a chave definida em `keystore.properties` (na raiz, fora do git) ou nas variáveis de ambiente `RESPIRA_KEYSTORE`, `RESPIRA_KEYSTORE_PASSWORD`, `RESPIRA_KEY_ALIAS` e `RESPIRA_KEY_PASSWORD`. Sem essa chave, o build gera um APK **sem assinatura**, para evitar publicar por engano um APK assinado com a chave de debug.

```properties
# keystore.properties (nunca versionar)
storeFile=caminho/para/respira-release.jks
storePassword=...
keyAlias=respira
keyPassword=...
```

## Limitações atuais e cuidados importantes

> **O Respira ainda está em desenvolvimento.** Antes de usá-lo para guardar informações financeiras importantes, leia as limitações abaixo. Esta seção descreve o comportamento real da versão atual.

### Sem login e sem contas de usuário

O app não tem login, senha, conta de usuário nem bloqueio por PIN ou biometria. Os dados ficam guardados só no armazenamento interno deste celular. Não existe sincronização entre aparelhos.

### Sem backup automático

O app **não** tem backup automático nem sincronização em nuvem própria.

- Se você **desinstalar** o app, os dados são apagados.
- Se você **trocar de celular** ou resetar o aparelho sem levar um arquivo de backup, os dados podem ser perdidos para sempre.
- Não existe recuperação de dados por conta de usuário.
- O Android pode incluir os dados do app no backup da sua conta Google ou na transferência para um celular novo, dependendo do aparelho e das suas configurações. **Isso não é garantido** e não deve ser tratado como backup.

**Como se proteger:**

- Em **Ajustes › Fazer backup**, salve um arquivo de backup com frequência, por exemplo no Google Drive ou no computador. O app mostra a data do último backup e lembra na tela inicial se ele tiver mais de 30 dias.
- Para recuperar, use **Ajustes › Restaurar backup**. Atenção: a restauração **substitui** todos os dados atuais deste celular.
- O arquivo de backup e o CSV **não são criptografados**. Guarde-os em um local seguro.

### Atualizações

O app não se atualiza sozinho e não avisa quando sai uma versão nova. Para atualizar:

1. Acesse o repositório oficial: https://github.com/Kaymevidal/Respira-Finan-as
2. Encontre a versão mais recente.
3. Faça um backup em **Ajustes › Fazer backup**.
4. Baixe o APK e instale **por cima** da versão atual, sem desinstalar. Desinstalar apaga os dados.

O Android só aceita instalar por cima se a versão nova for assinada com a mesma chave da versão instalada. Se o Android recusar a instalação, **não desinstale** sem antes fazer um backup.

### Privacidade

O app não tem permissão de internet: os dados não são enviados a nenhum servidor do Respira. O **ditado por voz** usa o serviço de reconhecimento de fala do seu celular (normalmente o do Google), que pode enviar o áudio para a internet. Se preferir, digite em vez de falar.

### Outras limitações

- Cada valor pode ter no máximo **R$ 999.999.999,99**. Valores maiores são recusados.
- O assistente entende os padrões de frase descritos acima. Frases muito diferentes podem não ser entendidas; nesse caso ele mostra exemplos do que sabe fazer.
- Transferências entre contas próprias ainda não existem como tipo de lançamento. Use "Ajustar saldo" ou lance uma saída e uma entrada.

### O que existe e o que ainda não existe

| Implementado | Ainda não existe |
|---|---|
| Dados locais em SQLite | Login e contas de usuário |
| Backup e restauração **manuais** de um arquivo | Backup automático e sincronização |
| Exportação para CSV | Importação de CSV |
| Lembretes de vencimento por notificação | Bloqueio por PIN ou biometria |
| Aviso de backup com mais de 30 dias | Aviso de nova versão e atualização automática |
