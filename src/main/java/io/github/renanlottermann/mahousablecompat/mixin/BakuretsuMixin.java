package io.github.renanlottermann.mahousablecompat.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.renanlottermann.mahousablecompat.ExplosaoEmBarcos;
import io.github.renanlottermann.mahousablecompat.ExplosaoEmBarcos.BarcoAtingido;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import stepsword.mahoutsukai.item.spells.mystic.MysticStaff.Bakuretsu;
import stepsword.mahoutsukai.item.spells.mystic.MysticStaff.FakeExplosion;

/** As duas explosões do cajado passam por aqui, e só quando o dano ao mundo está ligado no Mahou Tsukai. */
@Mixin(Bakuretsu.class)
public class BakuretsuMixin {
    @Shadow
    public int radius;

    @Shadow
    public float posX;

    @Shadow
    public float posY;

    @Shadow
    public float posZ;

    /**
     * Junta os blocos dos barcos aos do mundo antes de a explosão ser anunciada aos outros mods. Assim, os que
     * protegem terrenos e barcos também podem tirá-los da lista.
     */
    @WrapOperation(
            method = "explosionA",
            at = @At(value = "INVOKE", target = "Lstepsword/mahoutsukai/util/EffectUtil;tryFakeExplosion(Lstepsword/mahoutsukai/item/spells/mystic/MysticStaff/FakeExplosion;Ljava/util/List;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/player/Player;Ljava/lang/String;ZLjava/util/ArrayList;)V"))
    private void mahouSableCompat$atingirBarcos(
            FakeExplosion explosao,
            List<BlockPos> blocos,
            Entity alvo,
            Player jogador,
            String nome,
            boolean soltarItens,
            ArrayList<Entity> entidades,
            Operation<Void> original,
            Level level) {
        Vec3 centro = new Vec3(this.posX, this.posY, this.posZ);
        List<BarcoAtingido> barcos = ExplosaoEmBarcos.procurar(level, centro, this.radius, explosao);
        barcos.forEach(barco -> blocos.addAll(barco.blocos()));
        original.call(explosao, blocos, alvo, jogador, nome, soltarItens, entidades);
        ExplosaoEmBarcos.empurrar(level, centro, barcos);
    }
}
