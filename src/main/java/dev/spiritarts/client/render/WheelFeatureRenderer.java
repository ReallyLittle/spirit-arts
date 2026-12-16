package dev.spiritarts.client.render;

import dev.spiritarts.client.ClientWheels;
import dev.spiritarts.registry.ModItems;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Mahoraga's wheel lying flat above the head of a player who has it, turned 45° per notch. */
public class WheelFeatureRenderer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private final ItemRenderer items;
    private final ItemStack wheel = new ItemStack(ModItems.WHEEL);

    public WheelFeatureRenderer(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> ctx,
                                ItemRenderer items) {
        super(ctx);
        this.items = items;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, AbstractClientPlayerEntity player,
                       float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
        float angle = ClientWheels.angle(player.getId(), tickDelta);
        if (Float.isNaN(angle) || player.isInvisible()) return;
        matrices.push();
        // Feature space: y points down, origin at the neck; the head's top is at y = -0.5.
        float bob = MathHelper.sin(animationProgress * 0.08f) * 0.03f;
        // Lies flat like a halo, just above the head; it turns around its upright axis.
        matrices.translate(0, -0.78f + bob + (player.isInSneakingPose() ? 0.25f : 0f), 0);
        matrices.scale(0.9f, 0.9f, 0.9f);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        if (ClientWheels.adapting(player.getId())) { // a slight shiver while it works on something
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(animationProgress * 0.9f) * 1.2f));
        }
        items.renderItem(wheel, ModelTransformationMode.NONE, light, OverlayTexture.DEFAULT_UV, matrices, consumers,
                player.getWorld(), player.getId());
        matrices.pop();
    }
}
