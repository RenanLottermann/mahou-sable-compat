# Mahou Tsukai x Sable Compat

Mod de compatibilidade entre o [Mahou Tsukai](https://www.curseforge.com/minecraft/mc-mods/mahou-tsukai) e o [Sable](https://www.curseforge.com/minecraft/mc-mods/sable), a física do Create Aeronautics. Feito para o modpack [MineRpg](https://github.com/RenanLottermann/MineRpg), em Minecraft 1.21.1 (NeoForge).

## O que ele corrige

Usar as explosões do Mystic Staff num barco ou aeronave do Create Aeronautics travava o mundo inteiro.

O Sable guarda os blocos de cada barco numa área distante do mundo, acima de 20 milhões de blocos, e quem mira num barco recebe essa coordenada interna. O cajado a usava direto na explosão, que percorre os blocos somando 1 a um `float`. Nesse tamanho a soma não muda mais o número, e o laço nunca termina.

Com este mod, a explosão acontece onde o barco está no mundo:

| Magia do cajado | O que muda |
|---|---|
| Explosão grande | O alvo e os círculos mágicos ficam na posição real do barco |
| Explosões em área | Cada raio explode no ponto em que bateu |

A explosão fere quem está por perto e quebra o terreno em volta, mas **não quebra os blocos do barco**. O alvo da explosão grande é escolhido quando a magia começa a ser carregada: se o barco andar depois disso, ela acontece onde ele estava.

## Requisitos

| Item | Versão |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.255 ou mais recente da linha 21.1 |
| Mahou Tsukai | 1.21.1-v1.36.32 ou mais recente |
| Sable | 2.0.5 ou mais recente |

O mod precisa estar no servidor e no cliente.

## Desenvolvimento

É preciso ter o JDK 21, com a variável `JAVA_HOME` apontando para ele. No PowerShell, use `.\gradlew.bat` no lugar de `./gradlew`.

| Comando | O que faz |
|---|---|
| `./gradlew build` | Gera o `.jar` em `build/libs/` |
| `./gradlew runGameTestServer` | Roda os testes: monta barcos do Sable e solta as magias neles, sem abrir a tela do jogo |
| `./gradlew runClient` | Abre o jogo com o mod, o Mahou Tsukai e o Sable |

O código fica em `src/main/java/`: a conversão da posição em `MahouSableCompat.java` e um mixin para cada magia em `mixin/`. Os testes ficam em `src/gametest/` e não entram no `.jar`.

Se a correção parar de funcionar, os testes de explosão não falham: eles travam, como o jogo travava. Se o `runGameTestServer` não terminar em poucos minutos, é esse o motivo.

### Quando o Mahou Tsukai ou o Sable mudar de versão

1. Troque a versão e o `fileID` em `gradle.properties`, iguais aos do `manifest.json` do modpack.
2. Rode `./gradlew runGameTestServer`. Se o Mahou Tsukai tiver mudado as funções corrigidas aqui, o jogo para logo ao carregar, com um erro de mixin que cita `mahou_sable_compat`.
3. Se o próprio Mahou Tsukai passar a corrigir o problema, este mod pode sair do modpack.

### Atualizar o mod no modpack

Aumente o `mod_version` em `gradle.properties`, rode `./gradlew build` e troque o `.jar` em `modpack/overrides/mods/` do MineRpg pelo novo, apagando o antigo.
