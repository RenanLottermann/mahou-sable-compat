package io.github.renanlottermann.mahousablecompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.renanlottermann.mahousablecompat.MahouSableCompat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import stepsword.mahoutsukai.entity.mahoujin.BeamProjectileEntity;

/** Explosões em área: cada raio explode no ponto em que bateu. */
@Mixin(BeamProjectileEntity.class)
public class BeamProjectileEntityMixin {
    @ModifyExpressionValue(
            method = "onHit",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/HitResult;getLocation()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 mahouSableCompat$impactoNoMundo(Vec3 impacto) {
        return MahouSableCompat.posicaoNoMundo(((Entity) (Object) this).level(), impacto);
    }
}
