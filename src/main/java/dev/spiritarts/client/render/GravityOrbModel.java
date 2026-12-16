package dev.spiritarts.client.render;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.entity.GravityOrbEntity;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/** An 8x8x8 void core with four 3x3x3 satellites orbiting at 7 units. Texture: entity/gravity_orb.png. */
public class GravityOrbModel extends EntityModel<net.minecraft.entity.Entity> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(SpiritArts.id("gravity_orb"), "main");
    private static final int SATELLITES = 4;
    private static final float ORBIT = 7f;

    private final ModelPart root;
    private final ModelPart core;
    private final ModelPart satellites;

    public GravityOrbModel(ModelPart root) {
        this.root = root;
        this.core = root.getChild("core");
        this.satellites = root.getChild("satellites");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        root.addChild("core", ModelPartBuilder.create().uv(0, 0).cuboid(-4, -4, -4, 8, 8, 8), ModelTransform.NONE);
        ModelPartData sats = root.addChild("satellites", ModelPartBuilder.create(), ModelTransform.NONE);
        for (int i = 0; i < SATELLITES; i++) {
            double a = Math.PI * 2 * i / SATELLITES;
            sats.addChild("satellite" + i, ModelPartBuilder.create().uv(32, 0).cuboid(-1.5f, -1.5f, -1.5f, 3, 3, 3),
                    ModelTransform.pivot((float) Math.cos(a) * ORBIT, 0, (float) Math.sin(a) * ORBIT));
        }
        return TexturedModelData.of(data, 64, 32);
    }

    @Override
    public void setAngles(net.minecraft.entity.Entity entity, float limbAngle, float limbDistance, float animationProgress,
                          float headYaw, float headPitch) {
        satellites.yaw = animationProgress * 12f * MathHelper.RADIANS_PER_DEGREE;
        core.pivotY = MathHelper.sin(animationProgress * 0.2f);
        core.yaw = -animationProgress * 3f * MathHelper.RADIANS_PER_DEGREE;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        root.render(matrices, vertices, light, overlay, color);
    }
}
