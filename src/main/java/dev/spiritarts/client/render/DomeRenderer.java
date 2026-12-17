package dev.spiritarts.client.render;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.client.ClientDomes;
import dev.spiritarts.network.DomeViewPayload;
import foundry.veil.api.client.render.rendertype.VeilRenderType;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Draws every nearby dome as a full sphere through Veil (render type and shader in
 * {@code assets/spiritarts/pinwheel}). From outside: a near-black ball. From inside: the dome's interior — for
 * Sensory Void, black space with drifting, twinkling stars — on every side.
 */
public final class DomeRenderer {
    private static final Identifier RENDER_TYPE = SpiritArts.id("dome");
    private static final int LAT = 24, LON = 48;

    private DomeRenderer() {}

    public static void render(WorldRenderContext ctx) {
        if (ClientDomes.views().isEmpty() || ctx.consumers() == null || dev.spiritarts.client.ClientStandoff.inArena()) return;
        RenderLayer layer = VeilRenderType.get(RENDER_TYPE);
        if (layer == null) return;
        Vec3d cam = ctx.camera().getPos();
        MatrixStack stack = ctx.matrixStack() != null ? ctx.matrixStack() : new MatrixStack();
        float time = ((ctx.world().getTime() % 24000L) + ctx.tickCounter().getTickDelta(false)) / 20f;
        VertexConsumerProvider consumers = ctx.consumers();
        VertexConsumer buf = consumers.getBuffer(layer);
        for (DomeViewPayload.View v : ClientDomes.views()) {
            stack.push();
            stack.translate(v.center().x - cam.x, v.center().y - cam.y, v.center().z - cam.z);
            sphere(buf, stack.peek().getPositionMatrix(), v.radius(), v.inside(), time, style(v.type()));
            stack.pop();
        }
        if (consumers instanceof VertexConsumerProvider.Immediate immediate) immediate.draw(layer);
    }

    /**
     * Colour carries the mode for the shader: red 1 = seen from inside, green = twinkle phase. UVs are the sphere's
     * longitude/latitude, slowly turning so the stars drift.
     */
    /** Which look the shader draws, sent in the blue channel: 0 = Sensory Void, 255 = Idle Death Gamble's arcade. */
    private static int style(Identifier type) {
        return switch (type.getPath()) {
            case "idle_death_gamble" -> 255;
            case "self_embodiment_of_perfection" -> 128; // hands
            default -> 0;
        };
    }

    private static void sphere(VertexConsumer buf, Matrix4f m, float r, boolean inside, float time, int blue) {
        int red = inside ? 255 : 0;
        int green = (int) ((time * 0.25f % 1f) * 255);
        float drift = time * 0.004f;
        for (int i = 0; i < LAT; i++) {
            float t0 = MathHelper.PI * i / LAT, t1 = MathHelper.PI * (i + 1) / LAT;
            for (int j = 0; j < LON; j++) {
                float p0 = MathHelper.TAU * j / LON, p1 = MathHelper.TAU * (j + 1) / LON;
                float u0 = (float) j / LON + drift, u1 = (float) (j + 1) / LON + drift;
                float v0 = (float) i / LAT, v1 = (float) (i + 1) / LAT;
                // both windings, so it shows from either side whatever the culling
                quad(buf, m, r, t0, p0, u0, v0, t1, p0, u0, v1, t1, p1, u1, v1, t0, p1, u1, v0, red, green, blue);
                quad(buf, m, r, t0, p0, u0, v0, t0, p1, u1, v0, t1, p1, u1, v1, t1, p0, u0, v1, red, green, blue);
            }
        }
    }

    private static void quad(VertexConsumer buf, Matrix4f m, float r,
                             float ta, float pa, float ua, float va, float tb, float pb, float ub, float vb,
                             float tc, float pc, float uc, float vc, float td, float pd, float ud, float vd,
                             int red, int green, int blue) {
        vertex(buf, m, r, ta, pa, ua, va, red, green, blue);
        vertex(buf, m, r, tb, pb, ub, vb, red, green, blue);
        vertex(buf, m, r, tc, pc, uc, vc, red, green, blue);
        vertex(buf, m, r, td, pd, ud, vd, red, green, blue);
    }

    private static void vertex(VertexConsumer buf, Matrix4f m, float r, float theta, float phi, float u, float v,
                               int red, int green, int blue) {
        float s = MathHelper.sin(theta);
        float x = r * s * MathHelper.cos(phi), y = r * MathHelper.cos(theta), z = r * s * MathHelper.sin(phi);
        buf.vertex(m, x, y, z).texture(u, v).color(red, green, blue, 255);
    }
}
