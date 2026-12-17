package dev.spiritarts.client.render;

import dev.spiritarts.entity.TransfiguredHumanEntity;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Mahito's transfigured human: a grey, stretched-out, twisted villager. No new model or texture files. */
public class TransfiguredHumanRenderer extends BipedEntityRenderer<TransfiguredHumanEntity, TransfiguredHumanModel> {
    private static final Identifier SKIN = Identifier.ofVanilla("textures/entity/zombie_villager/zombie_villager.png");

    public TransfiguredHumanRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new TransfiguredHumanModel(ctx.getPart(EntityModelLayers.ZOMBIE_VILLAGER)), 0.4f);
    }

    @Override
    public Identifier getTexture(TransfiguredHumanEntity e) { return GrayTextures.of(SKIN); }

    @Override
    protected void scale(TransfiguredHumanEntity e, MatrixStack m, float amount) {
        m.scale(0.8f, 1.3f, 0.8f); // gaunt and too tall
    }
}
