package dev.spiritarts.mixin.client;

import dev.spiritarts.client.ClientStandoff;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In the gamble arena the only things you see are the other person and the trains: no hand or held item. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "renderHand", at = @At("HEAD"), cancellable = true)
    private void spiritarts$noHand(CallbackInfo ci) { if (ClientStandoff.inArena()) ci.cancel(); }
}
