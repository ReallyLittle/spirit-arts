package dev.spiritarts.client;

import dev.spiritarts.network.DomeViewPayload;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

/**
 * Self-Embodiment of Perfection from inside: dozens of big pale hands reach in from the dome wall toward the middle,
 * their fingers slowly curling and opening. Built from block shapes (like the gamble trains), so no new model files.
 */
public final class ClientHands {
    private ClientHands() {}

    private static final String TYPE = "self_embodiment_of_perfection";
    private static final int HANDS = 44;
    private static final float SIZE = 2.2f;
    private static final BlockState SKIN = Blocks.WHITE_TERRACOTTA.getDefaultState();
    private static final int LIGHT = LightmapTextureManager.pack(11, 11);

    static void render(WorldRenderContext ctx) {
        if (ctx.consumers() == null || ClientStandoff.inArena()) return;
        MatrixStack stack = ctx.matrixStack() != null ? ctx.matrixStack() : new MatrixStack();
        Vec3d cam = ctx.camera().getPos();
        float time = ((ctx.world().getTime() % 24000L) + ctx.tickCounter().getTickDelta(false)) / 20f;
        for (DomeViewPayload.View v : ClientDomes.views()) {
            if (!v.inside() || !v.type().getPath().equals(TYPE)) continue;
            double golden = Math.PI * (3 - Math.sqrt(5));
            for (int i = 0; i < HANDS; i++) {
                double y = 1 - 2 * (i + 0.5) / HANDS; // even spread over the sphere
                if (y < -0.25) continue;               // the floor hides the bottom
                double r = Math.sqrt(1 - y * y), a = golden * i;
                Vec3d n = new Vec3d(Math.cos(a) * r, y, Math.sin(a) * r);
                Vec3d base = v.center().add(n.multiply(v.radius() - 0.4));
                stack.push();
                stack.translate(base.x - cam.x, base.y - cam.y, base.z - cam.z);
                stack.multiply(new Quaternionf().rotationTo(0f, 1f, 0f, (float) -n.x, (float) -n.y, (float) -n.z));
                stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 137.5f));
                stack.scale(SIZE, SIZE, SIZE);
                float curl = 0.25f + 0.45f * (float) (0.5 + 0.5 * Math.sin(time * 1.1 + i * 1.7));
                hand(stack, ctx.consumers(), curl);
                stack.pop();
            }
        }
    }

    /** One hand in local space: +y points into the dome. */
    private static void hand(MatrixStack s, VertexConsumerProvider c, float curl) {
        box(s, c, -0.22f, -1.6f, -0.16f, 0.44f, 1.6f, 0.32f);   // forearm, coming out of the wall
        box(s, c, -0.36f, 0f, -0.12f, 0.72f, 0.75f, 0.24f);      // palm
        float[] fx = {-0.34f, -0.16f, 0.02f, 0.2f};
        float[] len = {0.38f, 0.46f, 0.44f, 0.34f};
        for (int f = 0; f < 4; f++) {
            s.push();
            s.translate(fx[f] + 0.07f, 0.75f, 0f);
            s.multiply(RotationAxis.POSITIVE_X.rotation(curl));
            box(s, c, -0.07f, 0f, -0.07f, 0.14f, len[f], 0.14f);
            s.translate(0f, len[f], 0f);
            s.multiply(RotationAxis.POSITIVE_X.rotation(curl));
            box(s, c, -0.065f, 0f, -0.065f, 0.13f, len[f] * 0.8f, 0.13f);
            s.pop();
        }
        s.push(); // thumb, angled out to the side
        s.translate(0.36f, 0.2f, 0f);
        s.multiply(RotationAxis.NEGATIVE_Z.rotation(0.7f));
        s.multiply(RotationAxis.POSITIVE_X.rotation(curl * 0.6f));
        box(s, c, -0.075f, 0f, -0.075f, 0.15f, 0.42f, 0.15f);
        s.pop();
    }

    private static void box(MatrixStack s, VertexConsumerProvider c, float x, float y, float z, float w, float h, float d) {
        s.push();
        s.translate(x, y, z);
        s.scale(w, h, d);
        MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(SKIN, s, c, LIGHT, OverlayTexture.DEFAULT_UV);
        s.pop();
    }
}
