package dev.spiritarts.mixin.client;

import dev.spiritarts.client.ClientStandoff;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No sky, sun or clouds in the gamble arena: only the white glow. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void spiritarts$noSky(CallbackInfo ci) { if (ClientStandoff.inArena()) ci.cancel(); }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void spiritarts$noClouds(CallbackInfo ci) { if (ClientStandoff.inArena()) ci.cancel(); }
}
