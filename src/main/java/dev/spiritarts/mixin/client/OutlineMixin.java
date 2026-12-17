package dev.spiritarts.mixin.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Six Eyes overload: nearby living things glow through walls (ClientSixEyes). */
@Mixin(MinecraftClient.class)
public class OutlineMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void spiritarts$sixEyes(Entity e, CallbackInfoReturnable<Boolean> cir) {
        if (dev.spiritarts.client.ClientSixEyes.outlines(e)) cir.setReturnValue(true);
    }
}
