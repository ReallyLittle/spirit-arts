package dev.spiritarts.client.render;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.entity.HollowPurpleEntity;
import foundry.veil.api.client.render.rendertype.VeilRenderType;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/**
 * Hollow Purple: glowing layers that always face the camera, drawn by the {@code hollow_purple} shader with additive
 * blending — a wide purple halo with a bright ring, two churning swirls turning opposite ways, and a white-hot core
 * with a crackling rim. The vertex colour tells the shader which layer it is (blue) and gives each swirl a seed (red).
 */
public class HollowPurpleRenderer extends EntityRenderer<HollowPurpleEntity> {
    private static final Identifier RENDER_TYPE = SpiritArts.id("hollow_purple");
    private static final int HALO = 0, SWIRL = 128, CORE = 255;

    public HollowPurpleRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        shadowRadius = 0f;
    }

    @Override
    public boolean shouldRender(HollowPurpleEntity e, net.minecraft.client.render.Frustum f, double x, double y, double z) {
        return true; // far bigger than its hitbox
    }

    @Override
    public void render(HollowPurpleEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider consumers, int light) {
        RenderLayer layer = VeilRenderType.get(RENDER_TYPE);
        if (layer == null) return;
        float t = e.age + delta;
        float r = e.radius() * Math.min(1f, 0.3f + t / 8f);
        float pulse = 1f + 0.04f * MathHelper.sin(t * 0.9f);
        m.push();
        m.translate(0, e.getHeight() * 0.5, 0);
        m.multiply(dispatcher.getRotation());
        Matrix4f mat = m.peek().getPositionMatrix();
        VertexConsumer buf = consumers.getBuffer(layer);
        quad(buf, mat, r * 2.6f * pulse, t * 0.02f, 0, HALO);
        quad(buf, mat, r * 1.1f, t * 0.18f, 40, SWIRL);
        quad(buf, mat, r * 1.05f, -t * 0.25f, 170, SWIRL);
        quad(buf, mat, r * pulse, t * 0.05f, 0, CORE);
        m.pop();
    }

    /** A camera-facing square of half-size {@code s}; its UVs (−1..1) are turned by {@code rot} so the pattern spins. */
    private static void quad(VertexConsumer buf, Matrix4f mat, float s, float rot, int seed, int kind) {
        float c = MathHelper.cos(rot), sn = MathHelper.sin(rot);
        float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int pass = 0; pass < 2; pass++) { // both windings, whatever the culling
            for (int k = 0; k < 4; k++) {
                float[] p = corners[pass == 0 ? k : 3 - k];
                float u = p[0] * c - p[1] * sn, v = p[0] * sn + p[1] * c;
                buf.vertex(mat, p[0] * s, p[1] * s, 0).texture(u, v).color(seed, 0, kind, 255);
            }
        }
    }

    @Override public Identifier getTexture(HollowPurpleEntity e) { return null; }
}
