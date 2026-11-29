# Decisões técnicas, ambiguidades e plano

## Ambiente encontrado (28/11/2026)

- Pasta do projeto vazia, sem repositório Git.
- Windows 11, sem JDK, sem Android SDK e sem emulador.
- Instalado com autorização do responsável (somente na pasta do usuário, sem alterar variáveis
  de ambiente do sistema):
  - JDK Temurin 21 em `%USERPROFILE%\.jdks\`
  - Android SDK em `%LOCALAPPDATA%\Android\Sdk` (platform 37.1, build-tools 37.0.0)
- **Sem emulador** (decisão do responsável). Os testes de interface rodam na JVM com Robolectric.

## Decisões técnicas

| Tema | Decisão | Motivo |
|---|---|---|
| Módulos | Um módulo `app`, separado por pacotes (`data`, `domain`, `ui`, `speech`, `sentencerules`, `accessibility`) | Evita abstração excessiva no MVP |
| Injeção de dependências | Manual (`AppContainer`) | Poucas dependências; testes substituem o contêiner |
| SDK | `minSdk 35`, `targetSdk 36`, `compileSdk 37.1` | O requisito é Android 15 ou superior; `compileSdk` é exigido pelo Compose atual |
| Persistência | Room (categorias, cartões, frase atual) e DataStore (preferências) | Pedido no escopo |
| Frase atual | `PhraseSession` no escopo da aplicação, gravada no Room a cada mudança | Sobrevive a rotação, navegação e encerramento do processo |
| Voz | Somente vozes **instaladas e offline** | Vozes de rede enviariam as frases a servidores externos |
| Fotografias | Copiadas, reduzidas e regravadas em JPEG no armazenamento privado | Sem caminhos frágeis; remove metadados (inclusive localização) |
| Backup | `allowBackup=false` e regras de extração excluindo tudo | Dados de criança não saem do aparelho |
| Pictogramas | Desenhos vetoriais próprios, gerados por `tools/gerar_recursos.py` | Sem dependência de licença de terceiros (ARASAAC proíbe uso comercial) |
| Ícones de interface | Vetores próprios | `material-icons-extended` deixou de ser publicado |
| Testes de interface | Compose UI Test + Robolectric + Roborazzi (capturas) | Não há emulador nem dispositivo |

## Ambiguidades e como foram resolvidas

1. **Sugestão automática ou mediante aceite?** O exemplo mostra a frase já completada e o item
   "APAGAR desfaz inclusive uma sugestão adicionada automaticamente". As sugestões são
   inseridas automaticamente, sempre com rótulo "Sugestão" e borda tracejada, e podem ser
   desligadas pelo responsável. Com a opção desligada, ainda é possível pedir "Ver sugestões"
   em um cartão e adicioná-las manualmente.
2. **"APAGAR" remove o último da tela ou o último inserido?** Remove o último **inserido**
   (maior `insertionOrder`). Uma sugestão pode ter sido inserida no meio da frase visual.
3. **O que acontece com uma sugestão quando a criança remove a palavra que a originou?**
   A sugestão dependente é removida junto, para não deixar "quero" ou "com" soltos mudando o
   sentido. Escolhas da criança nunca são removidas automaticamente. Por isso o modelo
   `PhraseToken` ganhou o campo `anchorIds`.
4. **Sugestão removida pode voltar sozinha?** Não. As regras só são avaliadas para o cartão
   que a criança acabou de inserir.
5. **Ambiguidade.** Nenhuma sugestão é feita se a frase contém qualquer negação, e as
   sugestões já inseridas são retiradas quando a criança acrescenta uma. "Parar" não
   recebe "quero". "Com" só é sugerido quando há "Eu" ou "Quero" antes da ação de
   deslocamento ("Passear Papai" pode significar que o papai foi passear).
6. **"Restaurar conteúdo inicial" x "apagar dados".** Restaurar volta os itens originais ao
   padrão e mantém o que o responsável criou. "Apagar dados personalizados" remove tudo,
   inclusive fotos, frase, preferências e PIN.
7. **Excluir itens originais.** Cartões e categorias originais só podem ser desativados; os
   criados pelo responsável podem ser excluídos.
8. **Quantidade de opções.** É o número de cartões por página (4, 9 ou 16), com botões
   visíveis "Anterior" e "Próxima".
9. **Barreira sem PIN.** Sem PIN, a área do responsável pede o resultado de uma soma.
10. **PIN esquecido.** Não há recuperação dentro do aplicativo; é preciso limpar os dados nas
    Configurações do Android.
11. **Gênero.** "Professor ou professora" e "Amigo ou amiga" são o padrão; o responsável pode
    editar a palavra e o texto falado.
12. **Símbolo de clínica.** A cruz vermelha é um emblema protegido; usamos uma cruz verde.

13. **Reorganizar a frase.** O menu de cada palavra tem "Mover para antes" e "Mover para
    depois" (sem arrastar). Só as escolhas da criança se movem; as sugestões, que dependiam da
    ordem anterior, são retiradas. "APAGAR" continua desfazendo a última inclusão.

## Ajustes para seguir o documento do projeto (28/11/2026)

14. **Cor das sugestões.** Amarelo, com contorno tracejado escuro e rótulo. O destaque da
    palavra falada passou a ser verde para não se confundir.
15. **Abrir o menu da palavra.** Segurar por 2 segundos. Como nenhuma ação pode depender só de
    gesto, o botão "Organizar" faz o mesmo caminho. Um toque simples não faz nada.
16. **Duas colunas em pé.** Qualquer janela com 560 dp ou mais usa frase à esquerda e
    categorias à direita. O documento também diz, na "Tela 2", "frase abaixo das categorias";
    foi seguida a seção 2.3.1.
17. **Barra de sugestões.** Complementa as duas regras automáticas, que não mudaram. As palavras
    da barra nunca entram sozinhas.
18. **Origem `PICKED`.** Próxima palavra tocada na barra: aparece como sugestão, mas vale como
    escolha da criança (pode ser movida e não é removida sozinha). Ligações entre duas palavras
    continuam como `SUGGESTION`.
19. **Negação.** Nada é inserido no meio da frase. A barra ainda oferece a próxima palavra
    (por exemplo, "Eu não" → "Quero"), porque é um toque explícito no final.

## Distribuição (29/11/2026)

20. **APK publicado.** Versão `release` (R8), assinada com chave própria guardada fora do
    repositório. A versão `debug` não é distribuída. Quem tinha a `debug` precisa desinstalá-la.
21. **Site.** HTML, CSS e JavaScript sem dependências em `site/`, publicado no GitHub Pages. Sem
    cookies, estatísticas ou recursos de outros domínios. O APK fica nas versões (Releases) do
    GitHub, não no repositório.
22. **Demonstração no navegador.** Copia as regras de sugestão em `site/motor.js`, conferidas
    contra as do aplicativo por `tools/conferir_motor.js`.
23. **Voz da demonstração.** ElevenLabs, gerada antes da publicação, um áudio por palavra. A
    chave não vai para o site nem para o repositório, e frases de visitantes não são enviadas a
    ninguém. A frase soa menos natural do que uma gravação inteira. O aplicativo não mudou.

## Plano

1. Projeto Gradle, domínio, motor de regras e testes unitários.
2. Dados (Room, DataStore, fotos) e voz (TextToSpeech).
3. Fluxo principal: abertura, categorias, frase, falar.
4. Área do responsável e acabamento (pictogramas, acessibilidade, responsividade).
5. Testes de interface, capturas de tela, lint, APK e documentação.
