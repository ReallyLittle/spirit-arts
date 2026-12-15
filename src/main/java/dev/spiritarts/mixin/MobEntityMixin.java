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
        if (self.hasStatusEffect(ModEffects.OVERLOADED)) {
            self.getNavigation().stop();
            self.setVelocity(0, Math.min(0, self.getVelocity().y), 0);
            ci.cancel();
        }
    }
}
