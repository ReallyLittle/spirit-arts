package dev.spiritarts.client.render;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.ZombieEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.util.Identifier;

/** A Finger Bearer: the zombie body, huge and drained to a dark, sickly grey. */
public class FingerBearerRenderer extends ZombieEntityRenderer {
    private static final Identifier SKIN = Identifier.ofVanilla("textures/entity/zombie/zombie.png");

    public FingerBearerRenderer(EntityRendererFactory.Context ctx) { super(ctx); }

    @Override public Identifier getTexture(ZombieEntity e) { return GrayTextures.of(SKIN); }

    @Override
    protected void scale(ZombieEntity e, MatrixStack m, float amount) { m.scale(1.6f, 1.6f, 1.6f); }
}
