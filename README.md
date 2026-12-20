# Sunny - Seu companheiro mais útil do jogo ☀

Mod para **Minecraft Java 26.4** com **Fabric**.

| Item | Versão |
|---|---|
| Minecraft | 26.4 (Deep Freeze) |
| Loader | Fabric Loader 0.20.1 ou mais novo |
| Dependência | Fabric API 0.169.2+26.4 ou mais nova |
| Java | 25 |

## Como obter o .jar (sem instalar nada: o GitHub compila pra você)
1. Crie conta em github.com e um repositório novo (pode ser privado).
2. Envie TODOS os arquivos desta pasta (inclusive a pasta oculta `.github`) pelo botão "Add file > Upload files".
3. Abra a aba **Actions**. O build "Compilar o mod" roda sozinho (uns 5-10 min na primeira vez).
4. Quando ficar verde, clique nele e baixe **sunny-mod-jar** no fim da página. Dentro do zip está o `sunny-1.0.0.jar`.
5. Se ficar vermelho, copie as linhas que contêm `error:` do log e me mande.

## Como rodar
1. Instale o Fabric: https://fabricmc.net/use/installer/ (Minecraft 26.4, instalador 2.0 já baixa o Java 25 se precisar).
2. Baixe o **Fabric API** (Modrinth ou CurseForge) para 26.4.
3. Coloque `fabric-api-....jar` e `sunny-1.0.0.jar` na pasta `mods` (`%appdata%\.minecraft\mods` no Windows).
4. Abra o launcher com o perfil Fabric 26.4.

## Como jogar
- **Medalhão do Sunny** (botão direito) invoca o Sunny ou o chama de volta. Receita: 4 Fragmentos Solares + 4 Barras de Ouro + 1 Relógio (formato: S G S / G R G / S G S).
- **Fragmento Solar**: 3 pepitas de ouro + 1 corante amarelo + 1 tocha (dá 2).
- **Biscoito do Sunny**: 2 trigo + 1 açúcar + 1 Fragmento Solar (dá 4).
- **Cajado Solar**: Fragmento Solar + 2 gravetos em diagonal. Botão direito dispara um raio de sol.
- **Coração Solar**: 8 Fragmentos Solares + 1 diamante. Dê ao Sunny (botão direito): ele sobe de nível (mais vida e dano, até 3 vezes).
- **Falar**: botão direito com a mão vazia (fala aparece em uma caixa pequena no topo da tela).
- **Presentear**: botão direito segurando comida ou um item favorito. Aumenta a amizade; com amizade ele te dá comida, carne e outros itens de vez em quando.
- **Montar**: agache + botão direito com a mão vazia. Guie com WASD, agache para descer.
- Ele segue você, ataca monstros (raios de sol, calor forte, socos e chutes), avisa de minérios escondidos, e brilha no escuro.
- Se mudar de dimensão (Nether/End) use o Medalhão para trazê-lo.

## Personalizar
Na primeira vez que o jogo abre é criado `config/sunny.json`: tamanho, dano, vida, luz, tempo entre falas e presentes, lista de presentes, monstros ignorados e **todas as falas** (dicas e curiosidades). Edite, salve e reinicie o jogo.
Texturas: rode `python3 tools/make_textures.py` (precisa de `pip install pillow`) ou edite os PNGs em `src/main/resources/assets/sunny/textures`.
Receitas: arquivos em `src/main/resources/data/sunny/recipe`.

## Se der erro de compilação (esperado na primeira vez)
O 26.4 saiu há poucos dias e eu não pude compilar nem rodar aqui. Os pontos mais prováveis de ajuste:
- `client/SunnyRenderer.java`: nomes/pacotes das classes de renderização humanoide.
- `SunnyEntity.java`: `ValueInput/ValueOutput` (salvar dados), `ServerBossEvent` (caixa de fala), `isBrightOutside()` (luz), métodos de montaria.
- `item/SunStaffItem.java`: API de cooldown/durabilidade.
Me mande o log de erro e eu corrijo.
