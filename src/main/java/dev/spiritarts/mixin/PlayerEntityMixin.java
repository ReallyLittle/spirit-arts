package dev.spiritarts.mixin;

import dev.spiritarts.combat.BlackFlash;
import dev.spiritarts.combat.BlackFlashState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin extends LivingEntity implements BlackFlashState {
    @Unique
    private boolean spiritarts$blackFlashPrimed;

    protected PlayerEntityMixin(EntityType<? extends LivingEntity> type, World world) {
        super(type, world);
    }

    /** Decide before vanilla resets the attack cooldown counter. */
    @Inject(method = "attack", at = @At("HEAD"))
    private void spiritarts$primeBlackFlash(Entity target, CallbackInfo ci) {
        if (this.getWorld().isClient) return;
        this.spiritarts$blackFlashPrimed =
                BlackFlash.shouldTrigger((PlayerEntity) (Object) this, target, this.lastAttackedTicks);
    }

    /** Never let a primed Black Flash leak into a later, unrelated damage call. */
    @Inject(method = "attack", at = @At("RETURN"))
    private void spiritarts$clearBlackFlash(Entity target, CallbackInfo ci) {
        this.spiritarts$blackFlashPrimed = false;
        if (!this.getWorld().isClient) BlackFlash.afterAttack((PlayerEntity) (Object) this);
    }

    @Override
    public int spiritarts$ticksSinceSwing() {
        return this.lastAttackedTicks;
    }

    @Override
    public boolean spiritarts$consumeBlackFlash() {
        boolean primed = this.spiritarts$blackFlashPrimed;
        this.spiritarts$blackFlashPrimed = false;
        return primed;
    }
}
