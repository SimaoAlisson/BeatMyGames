# Como conectar as APIs

O Beat My Games funciona sem conta e sem chave. As conexões abaixo são opcionais.

Nenhuma chave de API do desenvolvedor vai no aplicativo. Cada pessoa usa a própria conta.

## RetroAchievements

Use esta conexão para ver, na ficha de cada jogo, as conquistas que você já adquiriu.

### 1. Crie a conta

1. Abra [https://retroachievements.org](https://retroachievements.org).
2. Toque em **Register** e crie uma conta gratuita.
3. Confirme o e-mail, se o site pedir.

### 2. Copie a chave da API

1. Entre na sua conta.
2. Abra o painel de controle: [https://retroachievements.org/controlpanel.php](https://retroachievements.org/controlpanel.php).
3. No app, em **Configurações**, o botão **Abrir painel do RetroAchievements** leva direto a essa página.
4. Procure o campo **Web API Key**.
5. Copie a chave inteira. Ela é pessoal: não publique, não envie para outras pessoas e não coloque no GitHub.

Se a chave não aparecer, use a opção de gerar ou redefinir a Web API Key no mesmo painel.

### 3. Cole no aplicativo

1. Abra o Beat My Games.
2. Toque no botão de configurações, no card superior.
3. Em **RetroAchievements**, ligue **Mostrar conquistas**.
4. Preencha:
   - **Usuário do RetroAchievements**: o mesmo nome usado no site
   - **Chave da API**: a Web API Key copiada no passo anterior
5. Toque em **Salvar RetroAchievements**.
6. Se os dados estiverem certos, aparece **RetroAchievements conectado**.

### 4. Veja as conquistas

1. Volte para a biblioteca.
2. Toque em um jogo retrô, ou segure o jogo para abrir a página completa.
3. A seção **RetroAchievements** mostra o progresso e só as conquistas que você já adquiriu.

O título e a plataforma do jogo no app precisam bater com o cadastro do RetroAchievements. Exemplos de plataforma: `Mega Drive`, `SNES`, `Game Boy Advance`, `Nintendo DS`, `PlayStation`.

Jogos de PC, PlayStation 4, PlayStation 5, Xbox e Switch em geral não estão no RetroAchievements. Nesses casos o app avisa que o jogo não foi encontrado.

### Se a conexão falhar

- Confira se o usuário está escrito igual ao do site.
- Cole a chave de novo, sem espaço no começo ou no fim.
- Gere uma chave nova no painel se a antiga tiver sido redefinida.
- Confirme que o celular está com internet.

## Conta do Beat My Games

A conta do próprio app é outra coisa. Ela serve para perfil, sincronização, amigos e bibliotecas compartilhadas.

1. Abra **Configurações**.
2. Toque em **Abrir conta**.
3. Crie a conta ou entre com usuário e senha.

Essa conta não pede chave de API. Sem login, a biblioteca continua só no aparelho.

## Busca de capas

A busca de capas na Steam e na Wikipedia não pede chave. Basta o celular ter internet.
