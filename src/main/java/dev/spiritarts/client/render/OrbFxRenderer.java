package dev.spiritarts.client.render;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.entity.OrbFxEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Draws an {@link OrbFxEntity} in its synced colour and size, spinning like the technique's other orbs. */
public class OrbFxRenderer extends EntityRenderer<OrbFxEntity> {
    private static final Identifier TEXTURE = SpiritArts.id("textures/entity/gravity_orb.png");
    private final GravityOrbModel model;

    public OrbFxRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        model = new GravityOrbModel(ctx.getPart(GravityOrbModel.LAYER));
        shadowRadius = 0f;
    }

    @Override
    public void render(OrbFxEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider consumers, int light) {
        m.push();
        m.translate(0, e.getHeight() * 0.5, 0);
        float s = e.size();
        m.scale(s, s, s);
        model.setAngles(e, 0, 0, (e.age + delta) * 6f, 0, 0);
        model.render(m, consumers.getBuffer(RenderLayer.getEntityTranslucentEmissive(TEXTURE)),
                LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, e.color());
        m.pop();
    }

    @Override public Identifier getTexture(OrbFxEntity e) { return TEXTURE; }
}
