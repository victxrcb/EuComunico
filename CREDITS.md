# Créditos e licenças

## Pictogramas

| Campo | Informação |
|---|---|
| Nome do conjunto | Pictogramas "Eu Comunico" |
| Autor | Projeto Eu Comunico (desenhados especificamente para este aplicativo, com assistência de IA — Claude, da Anthropic) |
| Fonte | `tools/gerar_recursos.py`, que gera `app/src/main/res/drawable/pic_*.xml` |
| Licença | A definir pelo responsável pelo projeto. Não derivam de nenhum conjunto de terceiros. |
| Alterações realizadas | Não se aplica: são originais |
| Atribuição no aplicativo | Área do responsável → "Sobre e créditos" |

Os ícones de interface (`ic_*.xml`, exceto os do ícone do aplicativo) e o som de seleção
(`res/raw/selecao.wav`) são gerados pelo mesmo script, nas mesmas condições.

## Ícone do aplicativo

| Campo | Informação |
|---|---|
| Fonte | `design/eu-comunico-icone.svg`, fornecido pelo responsável pelo projeto |
| Autor | A confirmar pelo responsável |
| Licença | A confirmar pelo responsável |
| Alterações realizadas | Convertido para vetor Android (`logo.xml`, `ic_launcher_foreground.xml`), com as mesmas formas e cores; versão de uma só cor derivada para o ícone temático (`ic_launcher_monochrome.xml`) |

**ARASAAC não é utilizado.** Caso venha a ser adotado: os materiais são distribuídos sob
CC BY-NC-SA, exigem atribuição (autor: Sergio Palao; origem: ARASAAC, <https://arasaac.org>;
propriedade: Governo de Aragão) e **não permitem uso comercial sem autorização**. Verifique o
modelo de distribuição antes, registre a licença nesta tabela e mostre a atribuição no app.

Antes de publicar, um profissional de Comunicação Aumentativa e Alternativa deve avaliar se os
desenhos são reconhecíveis para o público-alvo.

## Bibliotecas

Incluídas no aplicativo, todas sob Apache License 2.0:

- Kotlin e kotlinx.coroutines (JetBrains)
- AndroidX / Jetpack: Core, Activity, Lifecycle, Navigation, Compose, Material 3, Room, DataStore

Usadas somente nos testes (não vão no APK): JUnit 4 (EPL 1.0), Robolectric (MIT),
Roborazzi (Apache 2.0), AndroidX Test e Compose UI Test (Apache 2.0).

A voz é fornecida pelo mecanismo de texto em voz instalado no aparelho e não é distribuída
com o aplicativo.

## Site

| Item | Informação |
|---|---|
| Fonte tipográfica | Atkinson Hyperlegible Next, © 2020–2024 The Atkinson Hyperlegible Next Project Authors |
| Licença | SIL Open Font License 1.1 (`site/assets/fontes/OFL.txt`) |
| Origem | Pacote `@fontsource-variable/atkinson-hyperlegible-next` 5.2.6, subconjunto latino, sem alterações |
| Pictogramas, logotipo e capturas | Os mesmos do aplicativo, gerados por `tools/gerar_site.py` |
| Código QR | Gerado por `tools/gerar_site.py` com a biblioteca `qrcode` (BSD) |
| Voz da demonstração | Gerada com [ElevenLabs](https://elevenlabs.io), voz de biblioteca "Carla", por `tools/gerar_voz.py` (`site/assets/voz/`). Uso sujeito aos termos da ElevenLabs |
