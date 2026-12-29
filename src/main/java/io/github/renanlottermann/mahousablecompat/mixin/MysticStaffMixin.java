package io.github.renanlottermann.mahousablecompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.renanlottermann.mahousablecompat.MahouSableCompat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import stepsword.mahoutsukai.item.spells.mystic.MysticStaff.MysticStaff;

/** Explosão grande: o alvo escolhido pela mira do cajado, usado na explosão e nos círculos mágicos. */
@Mixin(MysticStaff.class)
public class MysticStaffMixin {
    @ModifyReturnValue(method = "getTargetBlock", at = @At("RETURN"))
    private Vec3 mahouSableCompat$alvoNoMundo(Vec3 alvo, Player player) {
        return MahouSableCompat.posicaoNoMundo(player.level(), alvo);
    }
}
