<<<<<<< HEAD
# Beat My Games

<p align="center">
  <img src="docs/icon.png" alt="Ícone do Beat My Games" width="96" />
</p>

Beat My Games é um app Android para organizar a biblioteca de jogos no próprio aparelho. A coleção fica dividida em **Jogando**, **Backlog** e **Beat**, com capas, busca e filtro por plataforma.

Cada jogo tem título, plataforma, status, observação e capa. A capa pode vir da galeria, da câmera ou da busca automática na Steam e na Wikipedia. Jogos pausados continuam em Jogando. Os títulos aparecem em ordem alfabética, em grade ou em lista.

A biblioteca, as capas e as observações ficam só no armazenamento local. A internet é usada apenas na busca de capas.

## Capturas

<p align="center">
  <img src="docs/screenshots/jogando.png" alt="Aba Jogando" width="220" />
  <img src="docs/screenshots/backlog.png" alt="Aba Backlog" width="220" />
  <img src="docs/screenshots/beat.png" alt="Aba Beat" width="220" />
</p>

## Recursos

- Abas Jogando, Backlog e Beat
- Visualização em grade ou lista
- Busca por título, plataforma ou observação
- Filtro por plataforma
- Cadastro com título, plataforma, status, observação e capa
- Capa pela galeria, câmera ou busca automática
- Busca de capas na Steam e na Wikipedia
- Status Pausado, que continua na aba Jogando
- Ações para começar, pausar, retomar, finalizar, dropar e editar

## Requisitos

- Android 8.0 (API 26) ou superior
- Android Studio Ladybug ou mais recente, ou JDK 17+
- Android SDK 35

## Como abrir

1. Clone o repositório.
2. Abra a pasta no Android Studio.
3. Espere o Gradle sincronizar. O arquivo `local.properties` é criado pelo Android Studio com o caminho do SDK.
4. Rode o app em um aparelho ou emulador.

## Como gerar o APK

No Windows:

```bat
gradlew.bat assembleDebug
```

No Linux ou macOS:

```bash
chmod +x gradlew
./gradlew assembleDebug
```

O APK de debug sai em `app/build/outputs/apk/debug/app-debug.apk`.

Para instalar pelo ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Dados e capas

A biblioteca usa Room e fica no banco local `beat_my_games.db`. As capas são gravadas em WebP ou JPEG no armazenamento interno do app.

A busca de capas precisa de internet. O app consulta a loja da Steam e a Wikipedia em inglês e português, e a pessoa escolhe a imagem antes de salvar.

## Estrutura

```text
app/src/main/java/com/beatmygames/
  data/          banco, capas e busca
  ui/            telas, tema e componentes
app/src/main/res/  ícone, temas e textos
docs/              ícone e capturas do README
```

## Licença

Este projeto ainda não tem uma licença publicada. Sem um arquivo `LICENSE`, o código permanece com todos os direitos reservados.
=======
# BeatMyGames
Organize sua biblioteca de jogos no Android: Jogando, Backlog e Beat, com capas, busca e dados só no aparelho.
>>>>>>> 7afd241b5104fb51010ff48824c42558eec82ea8
