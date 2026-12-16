package dev.spiritarts.mixin.client;

import dev.spiritarts.client.ClientBlackFlash;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Black Flash camera shake: a short, decaying jolt added on top of the player's view. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow public abstract float getYaw();
    @Shadow public abstract float getPitch();

    @Inject(method = "update", at = @At("TAIL"))
    private void spiritarts$blackFlashShake(BlockView area, Entity focused, boolean thirdPerson, boolean inverseView,
                                            float tickDelta, CallbackInfo ci) {
        float yaw = ClientBlackFlash.shakeYaw(tickDelta), pitch = ClientBlackFlash.shakePitch(tickDelta);
        if (yaw != 0f || pitch != 0f) setRotation(getYaw() + yaw, getPitch() + pitch);
    }
}
