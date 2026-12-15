package dev.spiritarts.mixin;

import dev.spiritarts.dome.DomeProtection;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Explosions don't destroy a live dome's shell. */
@Mixin(Explosion.class)
public abstract class ExplosionMixin {
    @Shadow @Final private World world;

    @Inject(method = "affectWorld", at = @At("HEAD"))
    private void spiritarts$keepDomeShell(boolean particles, CallbackInfo ci) {
        ((Explosion) (Object) this).getAffectedBlocks().removeIf(pos -> DomeProtection.isProtected(world, pos));
    }
}
