package dev.spiritarts.mixin;

import dev.spiritarts.combat.CombatHooks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "modifyAppliedDamage", at = @At("RETURN"), cancellable = true)
    private void spiritarts$modifyDamage(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.getWorld().isClient) return;
        cir.setReturnValue(CombatHooks.modifyIncomingDamage(self, source, cir.getReturnValueF()));
    }

    /** Mahoraga's wheel: harmful effects you're fully adapted to can't be applied. */
    @Inject(method = "canHaveStatusEffect", at = @At("HEAD"), cancellable = true)
    private void spiritarts$adapted(net.minecraft.entity.effect.StatusEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.getWorld().isClient && !dev.spiritarts.adapt.Adaptation.canHaveEffect(self, effect)) cir.setReturnValue(false);
    }
}
