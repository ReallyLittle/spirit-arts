package dev.spiritarts.mixin;

import dev.spiritarts.registry.ModEffects;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An Overloaded mob doesn't think: no goals, no pathing, no targeting. */
@Mixin(MobEntity.class)
public abstract class MobEntityMixin {
    @Inject(method = "tickNewAi", at = @At("HEAD"), cancellable = true)
    private void spiritarts$overloaded(CallbackInfo ci) {
        MobEntity self = (MobEntity) (Object) this;
        if (self.hasStatusEffect(ModEffects.OVERLOADED) || self.hasStatusEffect(ModEffects.STUNNED)) {
            self.getNavigation().stop();
            self.setVelocity(0, Math.min(0, self.getVelocity().y), 0);
            ci.cancel();
        }
    }

    @Inject(method = "tryAttack", at = @At("HEAD"), cancellable = true)
    private void spiritarts$disarmed(net.minecraft.entity.Entity target, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (((MobEntity) (Object) this).hasStatusEffect(ModEffects.DISARMED)) cir.setReturnValue(false);
    }
}
