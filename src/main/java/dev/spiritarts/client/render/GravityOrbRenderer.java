package dev.spiritarts.client.render;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.entity.GravityOrbEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Draws the gravity orb full-bright, spinning its satellites. */
public class GravityOrbRenderer extends EntityRenderer<GravityOrbEntity> {
    private static final Identifier TEXTURE = SpiritArts.id("textures/entity/gravity_orb.png");
    private final GravityOrbModel model;

    public GravityOrbRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.model = new GravityOrbModel(context.getPart(GravityOrbModel.LAYER));
        this.shadowRadius = 0f;
    }

    @Override
    public void render(GravityOrbEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light) {
        matrices.push();
        matrices.translate(0, 0.25, 0);
        model.setAngles(entity, 0, 0, entity.age + tickDelta, 0, 0);
        model.render(matrices, consumers.getBuffer(RenderLayer.getEntityTranslucent(TEXTURE)),
                LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, 0xFFFFFFFF);
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, consumers, light);
    }

    @Override
    public Identifier getTexture(GravityOrbEntity entity) {
        return TEXTURE;
    }
}
