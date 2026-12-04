# Eu Comunico

Aplicativo Android de Comunicação Aumentativa e Alternativa (CAA): a criança escolhe cartões
com pictograma e palavra, monta a frase e o aplicativo a fala em português. Funciona sem
internet.

> Ferramenta complementar. Não faz diagnóstico nem tratamento e não substitui o
> acompanhamento profissional.

Aparelho de referência: Samsung Galaxy Tab S10 FE+ (13,1", 2880 × 1800), Android 15 ou
superior.

O APK instala em celulares e tablets com Android 15 ou superior; em celulares ainda não foi
testado.

**Site com demonstração e download:** <https://victxrcb.github.io/EuComunico/>

## Requisitos para compilar

| Item | Versão usada |
|---|---|
| JDK | 21 (Temurin) |
| Android SDK | platform `android-37.1`, build-tools 36 ou superior |
| Gradle | 9.9.3 (wrapper incluído) |
| Android Gradle Plugin / Kotlin | 9.5.3 / 2.4.21 |
| Python (só para regenerar desenhos) | 3.10+ |

Crie `local.properties` na raiz (o arquivo não é versionado):

```properties
sdk.dir=C\:/Users/SEU_USUARIO/AppData/Local/Android/Sdk
```

A primeira compilação precisa de internet para baixar dependências. O **aplicativo** não usa
internet.

## Compilar e testar (PowerShell)

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\jdk-21.0.13.1+2"   # ajuste à sua instalação

.\gradlew.bat :app:assembleDebug        # APK de debug
.\gradlew.bat :app:testDebugUnitTest    # testes unitários e de interface (JVM)
.\gradlew.bat :app:lintDebug            # análise estática
.\gradlew.bat :app:testDebugUnitTest "-Proborazzi.test.record=true"   # grava capturas
```

- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Relatório de testes: `app/build/reports/tests/testDebugUnitTest/index.html`
- Relatório do lint: `app/build/reports/lint-results-debug.html`
- Capturas de tela: `app/build/capturas/`

## Publicar uma versão

A chave de assinatura **não está no repositório**. O Gradle a procura em
`%USERPROFILE%\.eucomunico-assinatura\keystore.properties` (ou no caminho da variável
`EUCOMUNICO_KEYSTORE_PROPERTIES`), com `storeFile`, `storePassword`, `keyAlias` e
`keyPassword`. Faça cópia de segurança dessa pasta: sem a mesma chave, quem já instalou não
consegue atualizar sem apagar os dados. Sem a chave, o APK `release` sai sem assinatura.

1. Aumente `versionCode` e `versionName` em `app/build.gradle.kts`.
2. `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleRelease`
3. Teste o APK `release` em um tablet. Para instalar ao lado da versão em uso, compile com
   `"-PsufixoDeTeste=.teste"`.
4. Copie `app/build/outputs/apk/release/app-release.apk` como `EuComunico.apk` e crie a versão:
   `gh release create vX.Y.Z EuComunico.apk`
5. Atualize em `site/index.html` a versão, o tamanho e o SHA-256 do arquivo.

## Site

Fica em `site/` e é publicado pelo GitHub Pages a cada mudança em `main`
(`.github/workflows/site.yml`). Para ver localmente:
`python -m http.server --directory site`.

- `python tools/gerar_site.py` refaz pictogramas, capturas e código QR (usa `Pillow` e
  `qrcode`).
- `python tools/gerar_voz.py --voz ID_DA_VOZ` gera os áudios que faltam em `site/assets/voz`
  (opção `--refazer` para todos). A chave da ElevenLabs fica em
  `%USERPROFILE%\.eucomunico-assinatura\elevenlabs.key`, nunca no repositório. A voz atual é
  `oJebhZNaPllxk6W0LSBA`. Palavra nova ou refeita precisa ser ouvida antes de publicar.
- Ao mudar regras de sugestão, atualize `site/motor.js` e confira:

  ```powershell
  $env:CONFERIR_SITE = "1"
  .\gradlew.bat :app:testDebugUnitTest --tests "*ParidadeDoSiteTest" --rerun
  node tools/conferir_motor.js
  ```

## Instalar no aparelho

Usuários baixam o APK pelo site. Para instalar uma compilação local de desenvolvimento:

**Com cabo (adb):**

1. No tablet: Configurações → Sobre o tablet → Informações de software → toque 7 vezes em
   "Número de compilação". Em Opções do desenvolvedor, ligue "Depuração USB".
2. No computador:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
   ```

**Sem cabo:** copie o APK para o tablet, abra-o pelo app "Meus Arquivos" e permita instalar
apps dessa origem.

Em tablets Samsung, o **Bloqueador automático** (Configurações → Segurança e privacidade) pode
impedir as duas formas. Desligue-o só durante a instalação e ligue-o novamente.

### Preparar a voz (uma vez)

Área do responsável → **Voz** → "Instalar dados de voz" → Português (Brasil). Baixe os dados
com internet, volte e toque em "Verificar novamente" e "Testar voz". Depois, ative o modo
avião e teste de novo.

## Como usar

- **Criança:** COMEÇAR → categoria → cartões. Embaixo das categorias, **Sugestões** oferece
  palavras para completar a frase. Em cada palavra de "Minha Frase" há "Ouvir" e "Remover".
  Segurar a palavra por 2 segundos, ou usar o botão **Organizar**, abre também "Mover para
  antes/depois", "Trocar sugestão" e "Ver sugestões". Mover uma palavra retira as ligações
  sugeridas. APAGAR desfaz a última inclusão; LIMPAR TUDO pede confirmação; FALAR lê a frase
  e vira PARAR.
- **Responsável:** botão na tela de abertura. Sem PIN, responde a uma soma; com PIN, digita o
  PIN. Categorias, cartões, fotos, tamanho e quantidade de cartões, sugestões automáticas,
  barra de sugestões, som, voz, PIN e exclusão de dados ficam ali.

## Arquitetura

MVVM em um único módulo, com injeção manual (`AppContainer`).

```
app/src/main/java/br/com/eucomunico/
├── domain/          modelos, interfaces de repositório, frase, PIN, dados pessoais
│   └── phrase/      PhraseComposer (operações puras) e PhraseSession (estado da sessão)
├── sentencerules/   regras declarativas e motor determinístico (Kotlin puro)
├── data/            Room, DataStore, fotos privadas, conteúdo inicial
├── speech/          interface SpeechService, TextToSpeech e seleção de voz
├── accessibility/   foco visível, redução de movimento, áreas de toque
└── ui/              Compose: abertura, tela principal, área do responsável, tema
```

Fluxo da frase: `Tela → MainViewModel → PhraseSession → PhraseComposer + regras`
→ `StateFlow` (tela) e Room (persistência).

### Sugestões

**Automáticas** (entram sozinhas, podem ser desligadas):

| Regra | Condição | Resultado |
|---|---|---|
| `eu-acao-quero` | "Eu" seguido imediatamente de uma ação | insere "Quero" entre as duas |
| `deslocamento-pessoa-com` | ação de deslocamento seguida de pessoa, com "Eu" ou "Quero" antes | insere "Com" antes da pessoa |

**Barra de sugestões** (só entram quando tocadas, até seis por vez):

| Tipo | Exemplo |
|---|---|
| Ligação entre duas palavras | "Eu · Água" → "Quero", "Preciso de"; "Eu · Dor" → "Estou com"; "Passear · Escola" → "Na" |
| Próxima palavra | "Eu" → "Quero", "Não quero", "Estou", "Vou"; "Estou" → "Feliz", "Triste"… |
| Troca de sugestão | "Eu · Quero · Brincar" → trocar "Quero" por "Vou", "Preciso" ou "Gosto de" |

- Palavras vindas de sugestões são amarelas, com ícone e o rótulo "Sugestão".
- Nada é substituído, reordenado ou apagado entre os cartões escolhidos pela criança.
- Com negação na frase, nada é inserido no meio e as ligações existentes são retiradas; a barra
  continua oferecendo apenas a próxima palavra.
- "Parar" nunca recebe sugestão.
- Remover uma palavra retira também a ligação que dependia dela. Uma próxima palavra tocada na
  barra vale como escolha da criança e nunca é removida sozinha.
- Cartões desativados não são sugeridos. "No/na" e "do/da" só concordam nos cartões originais
  com o nome original; nos demais, usa-se "em", "de" ou "para".

Regras automáticas ficam em `sentencerules/SentenceRule.kt`; as da barra, em
`sentencerules/CompletionEngine.kt` e `Vocabulary.kt`. Cubra mudanças em
`SentenceRuleEngineTest` e `CompletionEngineTest`.

### Perfil da criança

Em "Perfil da criança", na área do responsável, informam-se faixa etária, nível de leitura e
nível de fala. O painel simples (somente cartões, cada toque fala a palavra, sem frase nem
sugestões) é sugerido quando um dos níveis está abaixo de Intermediário e o outro não é
Avançado. O interruptor "Painel simples" permite escolher manualmente; mudar um nível volta à
sugestão. A frase já montada é preservada. A faixa etária é apenas um registro.

### Pictogramas

Edite `tools/gerar_recursos.py` e execute `python tools/gerar_recursos.py`. Veja
[CREDITS.md](CREDITS.md). Decisões e ambiguidades estão em [docs/DECISOES.md](docs/DECISOES.md).

## Privacidade

- Nenhuma permissão de sistema é solicitada (nem internet); há teste automatizado para isso.
- Backup em nuvem e transferência entre aparelhos desativados.
- Fotos são copiadas para o armazenamento privado e regravadas sem metadados.
- Sem analytics, anúncios, rastreamento ou registro de frases em log.
- Somente vozes instaladas que declaram não precisar de rede são usadas.

## Limitações conhecidas

**Validação**

- No tablet de referência foram conferidas a instalação, a abertura e a tela principal da
  versão `debug`. Fala real, Photo Picker real, TalkBack, desempenho e modo avião precisam ser
  conferidos no aparelho (roteiro abaixo). Os testes de interface rodam na JVM (Robolectric).
- A densidade de tela do aparelho de referência (1440 × 900 dp) muda com o "Zoom da tela" do
  Android.
- Os testes automatizados rodam sobre a versão `debug`; a `release` (com R8) precisa ser
  conferida no aparelho a cada publicação. A **0.1.0 foi publicada sem esse teste**.
- `targetSdk` é 36, embora exista versão mais nova (aviso do lint).

**Produto**

- Android 15 (API 35) é o mínimo.
- Um mecanismo de voz de terceiros é outro aplicativo, com permissões próprias; o Eu Comunico
  só consegue exigir vozes que se declaram offline. Mecanismo que não liste vozes aparece como
  "sem voz em português".
- Sem backup nem exportação: desinstalar ou trocar de aparelho perde as personalizações.
- PIN esquecido só se resolve limpando os dados do app no Android (apaga as personalizações).
- A área do responsável continua aberta se o app for para segundo plano enquanto ela está na
  tela. Não há bloqueio de saída do aplicativo (use "Fixar app" do Android se necessário).
- Se o Android encerrar o app enquanto o seletor de fotos está aberto, é preciso entrar de
  novo na área do responsável e escolher a foto outra vez.
- As sugestões usam regras fixas por tipo de palavra. Não há conjugação de verbos nem
  concordância de gênero em sentimentos ("estou cansada" não existe), e frases pouco comuns
  podem não receber sugestão ou receber uma pouco natural.
- Em janelas baixas, o botão "Organizar" rola junto com a frase.
- "Professor ou professora" e "Amigo ou amiga" são falados assim até serem editados.
- Em janelas muito pequenas ou com fonte muito ampliada, é preciso rolar para ver a frase
  inteira (os comandos continuam fixos).
- Cartões sem opção de recorte ou rotação manual da foto.

## Roteiro de teste no tablet

- [ ] Instalar e abrir; COMEÇAR.
- [ ] Instalar a voz pt-BR; "Testar voz".
- [ ] Modo avião ligado: montar "Eu – Passear – Mamãe", FALAR, PARAR, Ouvir uma palavra.
- [ ] Girar o tablet com frase montada: frase à esquerda e categorias à direita.
- [ ] Montar "Eu – Água" e completar com "Quero" pela barra de sugestões.
- [ ] Segurar uma palavra por 2 segundos e trocar uma sugestão.
- [ ] Conferir se a hora no topo da tela está legível, também com o modo escuro ligado.
- [ ] Fechar o app pela lista de recentes e reabrir: a frase volta.
- [ ] Adicionar foto a um cartão, reabrir o app, remover a foto.
- [ ] TalkBack ligado: percorrer frase, cartões e comandos.
- [ ] Fonte e zoom de tela no máximo; "Remover animações" ligado.
- [ ] Ligar o som de seleção e conferir o volume.
- [ ] Definir PIN, sair, entrar de novo.
