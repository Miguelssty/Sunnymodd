# Sunny - Seu companheiro mais útil do jogo ☀

Mod para **Minecraft Java 1.21.11** com **Fabric**.

| Item | Versão |
|---|---|
| Minecraft | 1.21.11 |
| Loader | Fabric Loader 0.18.4 ou mais novo |
| Dependência | Fabric API 0.141.3+1.21.11 ou mais nova |
| Java | 21 |

## Como obter o .jar (sem instalar nada: o GitHub compila pra você)
1. Crie conta em github.com e um repositório novo (pode ser privado).
2. Envie TODOS os arquivos desta pasta (inclusive a pasta oculta `.github`) pelo botão "Add file > Upload files".
3. Abra a aba **Actions**. O build "Compilar o mod" roda sozinho (uns 5-10 min na primeira vez).
4. Quando ficar verde, clique nele e baixe **sunny-mod-jar** no fim da página. Dentro do zip está o `sunny-1.1.0.jar`.
5. Se ficar vermelho, copie as linhas que contêm `error:` do log e me mande.

## Como rodar
1. Instale o Fabric: https://fabricmc.net/use/installer/ (Minecraft 1.21.11).
2. Baixe o **Fabric API** (Modrinth ou CurseForge) para 1.21.11.
3. Coloque `fabric-api-....jar` e `sunny-1.1.0.jar` na pasta `mods` (`%appdata%\.minecraft\mods` no Windows).
4. Abra o launcher com o perfil Fabric 1.21.11.

## Como jogar
**Itens (mesa de trabalho)**
- **Fragmento Solar**: 3 pepitas de ouro + corante amarelo + tocha (dá 2).
- **Medalhão do Sunny**: S G S / G relógio G / S G S (S=Fragmento, G=barra de ouro). Botão direito invoca ou chama o Sunny.
- **Biscoito do Sunny**: 2 trigo + açúcar + Fragmento (dá 4). Presente favorito.
- **Cajado Solar**: Fragmento + 2 gravetos em diagonal. Dispara um raio de sol.
- **Coração Solar**: 8 Fragmentos ao redor de 1 diamante. Dê ao Sunny para subir de nível (até 3).
- **Torta Solar**: abóbora + açúcar + ovo + Fragmento. Enche a fome e dá Regeneração e Resistência ao Fogo.
- **Amuleto Solar**: S G S / G cenoura dourada G / S G S. No inventário, com o Sunny por perto, dá Visão Noturna (e Resistência ao Fogo com amizade 70+).
- **Sonar Solar**: S R S / R bússola R / S R S (R=redstone). Botão direito: o Sunny procura minérios escondidos num raio grande.
- **Lâmpada Solar** (bloco): vidro nos cantos, Fragmentos nas laterais, tocha no meio (dá 2). Ilumina no nível máximo.

**Interagir com o Sunny**
- Botão direito de mão vazia: ele fala (dicas e curiosidades). Aumenta a amizade.
- **Dropar um item (tecla Q) perto dele**: o Sunny vai até o item, pega como presente e **guarda**. Diga **"Sunny, devolve"** e ele larga no chão tudo que você deu (também larga se ele morrer). Guarda até 36 pilhas e salva junto com o mundo. Funciona com qualquer item e com a pilha inteira (Ctrl+Q); comida e favoritos dão mais amizade. Em modo sentinela só pega o que cair ao alcance. Opções `dropGifts...` no `config/sunny.json`.
- Botão direito com comida ou item favorito: presente. Com amizade ele te dá comida e itens de vez em quando.
- Agachar + botão direito de mão vazia: montar nele (solte e agache de novo para descer). Montado, a **barra de espaço** faz ele pular (segure para pular mais alto; força em `rideJumpPower`).

**Conversar por voz (Simple Voice Chat) — só com comandos**
Precisa do mod [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) no servidor e no jogo. Nada liga sozinho:
- `/sunnyvoz ligar` — liga a voz para você. Depois fale perto dele (até 16 blocos): **"Sunny, fica aqui"**, **"Sunny, me cura"**, etc. (as mesmas frases do chat; o nome "Sunny" é obrigatório).
- `/sunnyvoz desligar` — desliga. `/sunnyvoz status` — mostra o que falta configurar. `/sunnyvoz testar` — o Sunny fala uma frase.
- Quando a voz está ligada, **toda resposta dele é falada** (e continua aparecendo no chat). Ajuste o volume dele em *Voice Chat > Volumes > Sunny*.
- **Ouvir você** precisa de um serviço de reconhecimento de fala (o mod não faz isso sozinho). Em `config/sunny.json`: `voiceSttUrl` / `voiceSttApiKey` / `voiceSttModel` (padrão: OpenAI `whisper-1`, pago por uso; serve também um servidor local gratuito compatível, como faster-whisper-server/speaches).
- **A voz dele**: `voiceTtsMode: "builtin"` (padrão) é a voz própria do mod, fofinha e agudinha, grátis e sem internet. Para falar português de verdade com voz doce, use `"api"` (`voiceTtsUrl`, `voiceTtsVoice`, `voiceTtsInstructions`). Se o serviço falhar, volta para a voz própria.
- Tamanho: `scale` no config (padrão 1.25; configs antigas são atualizadas sozinhas).

**Conversar pelo chat (tecla T)** — escreva algo com o nome "Sunny":
- `Sunny, fica aqui` / `Sunny, vem`: modo sentinela ou seguir
- `Sunny, ataca` / `Sunny, pacífico`
- `Sunny, me cura` / `Sunny, tô com fome` (precisam de amizade e têm tempo de espera)
- `Sunny, acha minério`
- `Sunny, ilumina` / `Sunny, apaga`
- `Sunny, que horas são?` / `clima` / `onde estou`
- `Sunny, que bioma é esse?`: diz o bioma onde você está
- `Sunny, modo farol`: luz máxima por 1 minuto (`farolSeconds`, `farolLightLevel`)
- `Sunny, bateria`: mostra sua vida e fome. Ele também **avisa sozinho** quando estiverem baixas (`batteryWarnEnabled`, `batteryHealthLimit`, `batteryFoodLimit`)
- `Sunny, senta` / `fica parado`: ele senta; `Sunny, levanta` volta a te seguir
- `Sunny, conta uma história`: conta uma história da config, uma fala por vez (edite em `stories`, `storyLineSeconds`)
- `Sunny, pega isso`: traz até você os itens soltos no chão por perto (`fetchRadius`, `fetchMaxItems`)
- `Sunny, onde é minha casa?`: mostra as coordenadas da sua cama (ponto de renascimento)
- `Sunny, dica` / `curiosidade` / `piada` / `dança` / `status` / `ajuda`
- Outras frases ("oi", "obrigado", "estou triste"...) têm respostas por palavra-chave, editáveis em `config/sunny.json` (`chatIntents`).

**Conversa totalmente livre (opcional, usa IA)**
Em `config/sunny.json` coloque `"aiEnabled": true` e sua chave de API da Anthropic em `"aiApiKey"` (console.anthropic.com; é paga por uso e separada da assinatura do Claude.ai). Aí qualquer frase que não seja um pedido acima vai para a IA, que responde como o Sunny. NUNCA suba o `sunny.json` para o GitHub nem mostre a chave a ninguém. Sem internet ou com erro, ele volta às respostas locais.

## Personalizar
Na primeira vez que o jogo abre é criado `config/sunny.json`: tamanho, dano, vida, luz, tempo entre falas e presentes, lista de presentes, monstros ignorados e **todas as falas** (dicas e curiosidades). Edite, salve e reinicie o jogo.
Texturas: rode `python3 tools/make_textures.py` (precisa de `pip install pillow`) ou edite os PNGs em `src/main/resources/assets/sunny/textures`.
Receitas: arquivos em `src/main/resources/data/sunny/recipe`.

## Se der erro de compilação (esperado na primeira vez)
Eu não pude compilar nem rodar o jogo aqui. Os pontos mais prováveis de ajuste:
- `client/SunnyRenderer.java` (`extractRenderState`, pose de sentado) e nomes/pacotes das classes de renderização humanoide.
- `SunnyEntity.java`: `PlayerRideableJumping` (pulo montado), `ValueInput/ValueOutput` (salvar dados), `ServerBossEvent` (caixa de fala), `isBrightOutside()` (luz), métodos de montaria.
- `SunnyChat.java`: `getRespawnConfig()/respawnData()` (comando da casa/cama).
- `item/SunStaffItem.java`: API de cooldown/durabilidade.
Me mande o log de erro e eu corrijo.
