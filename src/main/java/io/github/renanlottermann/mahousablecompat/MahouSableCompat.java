package io.github.renanlottermann.mahousablecompat;

import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.core.Position;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;

/**
 * Compatibilidade entre o Mahou Tsukai e o Sable (a física do Create Aeronautics).
 *
 * <p>O Sable guarda os blocos de cada barco numa área distante do mundo, acima de 20 milhões de blocos, e quem
 * mira num barco recebe essa coordenada interna. O Mystic Staff a usava direto na explosão, que percorre os
 * blocos somando 1 a um {@code float}. Acima de 16.777.216 essa soma não muda mais o número, o laço nunca
 * termina e o servidor trava. Os mixins deste mod convertem a coordenada antes de a explosão ser criada.
 */
@Mod(MahouSableCompat.MOD_ID)
public class MahouSableCompat {
    public static final String MOD_ID = "mahou_sable_compat";

    /** Posição real no mundo de um ponto que pode estar dentro de um barco. Fora de um barco, devolve o próprio ponto. */
    public static Vec3 posicaoNoMundo(Level level, Vec3 posicao) {
        return SableCompanion.INSTANCE.projectOutOfSubLevel(level, (Position) posicao);
    }
}
