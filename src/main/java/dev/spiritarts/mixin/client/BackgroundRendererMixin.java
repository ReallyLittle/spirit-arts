package dev.spiritarts.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.spiritarts.client.ClientStandoff;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.FogShape;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The gamble arena glows softly white: white background, and white fog that the trains rush out of. */
@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
    @Shadow private static float red;
    @Shadow private static float green;
    @Shadow private static float blue;

    @Inject(method = "render", at = @At("TAIL"))
    private static void spiritarts$white(Camera camera, float tickDelta, ClientWorld world, int viewDistance,
                                         float skyDarkness, CallbackInfo ci) {
        if (!ClientStandoff.inArena()) return;
        red = green = blue = 0.97f;
        RenderSystem.clearColor(red, green, blue, 0f);
    }

    @Inject(method = "applyFog", at = @At("TAIL"))
    private static void spiritarts$fog(Camera camera, BackgroundRenderer.FogType fogType, float viewDistance,
                                       boolean thickFog, float tickDelta, CallbackInfo ci) {
        if (!ClientStandoff.inArena()) return;
        RenderSystem.setShaderFogStart(16f);
        RenderSystem.setShaderFogEnd(100f);
        RenderSystem.setShaderFogShape(FogShape.SPHERE);
    }
}
