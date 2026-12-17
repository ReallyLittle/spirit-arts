package dev.spiritarts.mixin.client;

import dev.spiritarts.client.ClientStandoff;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Idle Death Gamble standoff: neither player can move, jump or crouch until it ends. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void spiritarts$freeze(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
        if (!ClientStandoff.active()) return;
        movementForward = 0;
        movementSideways = 0;
        pressingForward = pressingBack = pressingLeft = pressingRight = false;
        jumping = false;
        sneaking = false;
    }
}
