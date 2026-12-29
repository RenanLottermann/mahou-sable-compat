package io.github.renanlottermann.mahousablecompat;

import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import stepsword.mahoutsukai.util.EffectUtil;

/**
 * Leva as explosões do Mystic Staff para os blocos dos barcos.
 *
 * <p>O Mahou Tsukai só procura blocos em volta da explosão, no mundo. Os blocos de um barco ficam guardados em
 * outro lugar, então é preciso procurá-los à parte, na posição e na rotação em que o barco está.
 */
public final class ExplosaoEmBarcos {
    /** Mesmo impulso por bloco que o Sable usa nas explosões normais. */
    private static final double IMPULSO_POR_BLOCO = 5;
    /** Mesmo limite que o Mahou Tsukai usa nos blocos do mundo. */
    private static final float RESISTENCIA_MAXIMA = 4000;

    private ExplosaoEmBarcos() {}

    /** Um barco e os blocos dele que a explosão alcança, nas coordenadas internas do barco. */
    public record BarcoAtingido(ServerSubLevel barco, List<BlockPos> blocos) {}

    /** Procura os barcos dentro da explosão. Não quebra nada. */
    public static List<BarcoAtingido> procurar(Level level, Vec3 centro, double raio, Explosion explosao) {
        AABB area = AABB.ofSize(centro, raio * 2, raio * 2, raio * 2);
        List<BarcoAtingido> atingidos = new ArrayList<>();
        for (SubLevelAccess subLevel : SableCompanion.INSTANCE.getAllIntersecting(level, new BoundingBox3d(area))) {
            if (subLevel instanceof ServerSubLevel barco) {
                List<BlockPos> blocos = blocosNaExplosao(level, barco, centro, raio, explosao);
                if (!blocos.isEmpty()) {
                    atingidos.add(new BarcoAtingido(barco, blocos));
                }
            }
        }
        return atingidos;
    }

    /** Empurra o que sobrou de cada barco para longe da explosão. Chamar depois de os blocos serem quebrados. */
    public static void empurrar(Level level, Vec3 centro, List<BarcoAtingido> atingidos) {
        SubLevelPhysicsSystem fisica = SubLevelPhysicsSystem.get(level);
        if (fisica == null) {
            return;
        }
        for (BarcoAtingido atingido : atingidos) {
            ServerSubLevel barco = atingido.barco();
            if (barco.isRemoved()) {
                continue; // não sobrou nada
            }
            // A posição e a força do impulso são nas coordenadas do barco
            Vec3 centroNoBarco = barco.logicalPose().transformPositionInverse(centro);
            RigidBodyHandle corpo = fisica.getPhysicsHandle(barco);
            for (BlockPos pos : atingido.blocos()) {
                if (level.getBlockState(pos).isAir() && encostaNoBarco(level, pos)) {
                    Vec3 bloco = pos.getCenter();
                    corpo.applyImpulseAtPoint(bloco, bloco.subtract(centroNoBarco).normalize().scale(IMPULSO_POR_BLOCO));
                }
            }
        }
    }

    private static List<BlockPos> blocosNaExplosao(
            Level level, ServerSubLevel barco, Vec3 centro, double raio, Explosion explosao) {
        Pose3dc pose = barco.logicalPose();
        BoundingBox3ic limites = barco.getPlot().getBoundingBox();
        // Área da explosão vista de dentro do barco, que pode estar girado
        BoundingBox3d area =
                new BoundingBox3d(AABB.ofSize(centro, raio * 2, raio * 2, raio * 2)).transformInverse(pose);
        int minX = Math.max(limites.minX(), Mth.floor(area.minX));
        int minY = Math.max(limites.minY(), Mth.floor(area.minY));
        int minZ = Math.max(limites.minZ(), Mth.floor(area.minZ));
        int maxX = Math.min(limites.maxX(), Mth.floor(area.maxX));
        int maxY = Math.min(limites.maxY(), Mth.floor(area.maxY));
        int maxZ = Math.min(limites.maxZ(), Mth.floor(area.maxZ));

        List<BlockPos> blocos = new ArrayList<>();
        Vector3d noMundo = new Vector3d();
        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            pose.transformPosition(noMundo.set(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
            if (noMundo.distanceSquared(centro.x, centro.y, centro.z) < raio * raio && quebra(level, pos, explosao)) {
                blocos.add(pos.immutable());
            }
        }
        return blocos;
    }

    /** As mesmas regras do Mahou Tsukai para os blocos do mundo. */
    private static boolean quebra(Level level, BlockPos pos, Explosion explosao) {
        BlockState estado = level.getBlockState(pos);
        return !estado.isAir()
                && !EffectUtil.unchangableBlock(estado.getBlock(), List.of(Blocks.OBSIDIAN))
                && estado.getExplosionResistance(level, pos, explosao) < RESISTENCIA_MAXIMA;
    }

    private static boolean encostaNoBarco(Level level, BlockPos pos) {
        for (Direction lado : Direction.values()) {
            if (!level.getBlockState(pos.relative(lado)).isAir()) {
                return true;
            }
        }
        return false;
    }
}
