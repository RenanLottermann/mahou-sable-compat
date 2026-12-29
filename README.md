# Mahou Tsukai x Sable Compat

Mod de compatibilidade entre o [Mahou Tsukai](https://www.curseforge.com/minecraft/mc-mods/mahou-tsukai) e o [Sable](https://www.curseforge.com/minecraft/mc-mods/sable), a física do Create Aeronautics. Feito para o modpack [MineRpg](https://github.com/RenanLottermann/MineRpg), em Minecraft 1.21.1 (NeoForge).

## O que ele faz

Usar as explosões do Mystic Staff num barco ou aeronave do Create Aeronautics travava o mundo inteiro.

O Sable guarda os blocos de cada barco numa área distante do mundo, acima de 20 milhões de blocos, e quem mira num barco recebe essa coordenada interna. O cajado a usava direto na explosão, que percorre os blocos somando 1 a um `float`. Nesse tamanho a soma não muda mais o número, e o laço nunca termina.

Com este mod, a explosão acontece onde o barco está no mundo e o atinge:

| Magia do cajado | Onde acontece |
|---|---|
| Explosão grande | Na posição real do barco, com os círculos mágicos |
| Explosões em área | No ponto em que cada raio bateu |

Isso vale para todo barco dentro da explosão, mesmo que a mira esteja em outro lugar:

- **Os blocos atingidos quebram**, com as regras que o Mahou Tsukai usa no terreno: não soltam itens, e obsidiana e bedrock resistem.
- **O que sobra é empurrado** para longe, com a força que o Sable usa nas explosões normais. Se o barco for partido ao meio, o Sable separa os pedaços.
- **O dano pode ser desligado** com a opção `MYSTIC_STAFF_WORLD_DAMAGE` do Mahou Tsukai, que vale para o terreno e para os barcos.
- **Mods de proteção continuam valendo**: eles recebem os blocos do barco no evento de explosão e podem tirá-los da lista.

O alvo da explosão grande é escolhido quando a magia começa a ser carregada. Se o barco andar depois disso, ela acontece onde ele estava.

## Requisitos

| Item | Versão |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.255 ou mais recente da linha 21.1 |
| Mahou Tsukai | 1.21.1-v1.36.32 ou mais recente |
| Sable | 2.0.5 ou mais recente |

O mod precisa estar no servidor e no cliente. O Create e o Create Aeronautics não são obrigatórios: entram só no ambiente de desenvolvimento, para testar com os barcos do modpack.

## Desenvolvimento

É preciso ter o JDK 21, com a variável `JAVA_HOME` apontando para ele. No PowerShell, use `.\gradlew.bat` no lugar de `./gradlew`.

| Comando | O que faz |
|---|---|
| `./gradlew build` | Gera o `.jar` em `build/libs/` |
| `./gradlew runGameTestServer` | Roda os testes: monta barcos do Sable e solta as magias neles, sem abrir a tela do jogo |
| `./gradlew runClient` | Abre o jogo com o mod, o Mahou Tsukai, o Sable, o Create e o Create Aeronautics |

O código fica em `src/main/java/`: a conversão da posição em `MahouSableCompat.java`, o dano aos barcos em `ExplosaoEmBarcos.java` e os mixins em `mixin/`. Os testes ficam em `src/gametest/` e não entram no `.jar`.

Se a correção da mira parar de funcionar, os testes das duas magias não falham: eles travam, como o jogo travava. Se o `runGameTestServer` não terminar em poucos minutos, é esse o motivo.

### Quando o Mahou Tsukai ou o Sable mudar de versão

1. Troque a versão e o `fileID` em `gradle.properties`, iguais aos do `manifest.json` do modpack. O Create e o Create Aeronautics, usados nos testes, também ficam ali.
2. Rode `./gradlew runGameTestServer`. Se o Mahou Tsukai tiver mudado as funções corrigidas aqui, o jogo para logo ao carregar, com um erro de mixin que cita `mahou_sable_compat`.
3. Se o próprio Mahou Tsukai passar a corrigir o problema, este mod pode sair do modpack.

### Atualizar o mod no modpack

Aumente o `mod_version` em `gradle.properties`, rode `./gradlew build` e troque o `.jar` em `modpack/overrides/mods/` do MineRpg pelo novo, apagando o antigo.
