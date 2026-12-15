package dev.spiritarts.mixin;

import dev.spiritarts.combat.SoulStrike;
import dev.spiritarts.combat.SoulStrikeState;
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
public abstract class PlayerEntityMixin extends LivingEntity implements SoulStrikeState {
    @Unique
    private boolean spiritarts$soulStrikePrimed;

    protected PlayerEntityMixin(EntityType<? extends LivingEntity> type, World world) {
        super(type, world);
    }

    /** Decide before vanilla resets the attack cooldown counter. */
    @Inject(method = "attack", at = @At("HEAD"))
    private void spiritarts$primeSoulStrike(Entity target, CallbackInfo ci) {
        if (this.getWorld().isClient) return;
        this.spiritarts$soulStrikePrimed =
                SoulStrike.shouldTrigger((PlayerEntity) (Object) this, target, this.lastAttackedTicks);
    }

    /** Never let a primed strike leak into a later, unrelated damage call. */
    @Inject(method = "attack", at = @At("RETURN"))
    private void spiritarts$clearSoulStrike(Entity target, CallbackInfo ci) {
        this.spiritarts$soulStrikePrimed = false;
    }

    @Override
    public boolean spiritarts$consumeSoulStrike() {
        boolean primed = this.spiritarts$soulStrikePrimed;
        this.spiritarts$soulStrikePrimed = false;
        return primed;
    }
}
