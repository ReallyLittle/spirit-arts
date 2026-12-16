package dev.spiritarts.client.render;

import dev.spiritarts.SpiritArts;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;

/** A glowing orb in one colour (Red's shot, Hollow Purple): the gravity orb model, tinted, scaled, full-bright. */
public class TintedOrbRenderer<T extends Entity> extends EntityRenderer<T> {
    private static final Identifier TEXTURE = SpiritArts.id("textures/entity/gravity_orb.png");
    private final GravityOrbModel model;
    private final int argb;
    private final float scale;

    public TintedOrbRenderer(EntityRendererFactory.Context context, int argb, float scale) {
        super(context);
        this.model = new GravityOrbModel(context.getPart(GravityOrbModel.LAYER));
        this.argb = argb;
        this.scale = scale;
        this.shadowRadius = 0f;
    }

    @Override
    public void render(T entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        matrices.push();
        matrices.translate(0, entity.getHeight() * 0.5, 0);
        matrices.scale(scale, scale, scale);
        model.setAngles(entity, 0, 0, (entity.age + tickDelta) * 2.5f, 0, 0);
        model.render(matrices, consumers.getBuffer(RenderLayer.getEntityTranslucentEmissive(TEXTURE)),
                LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, argb);
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, consumers, light);
    }

    @Override
    public Identifier getTexture(T entity) { return TEXTURE; }
}
