package dev.spiritarts.client.render;

import dev.spiritarts.entity.NailEntity;
import dev.spiritarts.registry.ModItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws a flying or stuck nail as its 3D item model, point first along its flight. */
public class NailRenderer extends EntityRenderer<NailEntity> {
    /** The models lie diagonally (see tools/art/tool_models.py): head-to-point axis in model space. */
    private static final Vector3f AXIS = new Vector3f(0.70710677f, 0.70710677f, 0f);
    /** Model centre to the tip, in blocks at scale 1. */
    private static final float TIP = 0.42f;
    public static final float SCALE = 0.6f;
    private static final ItemStack NAIL = new ItemStack(ModItems.NAIL);
    private static final ItemStack BLOOD = new ItemStack(ModItems.BLOOD_NAIL);

    public NailRenderer(EntityRendererFactory.Context ctx) { super(ctx); }

    @Override
    public void render(NailEntity nail, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
        float y = (float) Math.toRadians(MathHelper.lerp(tickDelta, nail.prevYaw, nail.getYaw()));
        float p = (float) Math.toRadians(MathHelper.lerp(tickDelta, nail.prevPitch, nail.getPitch()));
        Vector3f dir = new Vector3f(MathHelper.sin(y) * MathHelper.cos(p), MathHelper.sin(p), MathHelper.cos(y) * MathHelper.cos(p));
        draw(matrices, consumers, light, dir, 0.18f, false);
        super.render(nail, yaw, tickDelta, matrices, consumers, light);
    }

    /**
     * Draws a nail with its tip at the matrix origin, pointing along {@code dir}, the tip sunk {@code bury} blocks in.
     */
    public static void draw(MatrixStack matrices, VertexConsumerProvider consumers, int light, Vector3f dir, float bury, boolean blood) {
        if (dir.lengthSquared() < 1e-6f) return;
        matrices.push();
        matrices.multiply(new Quaternionf().rotationTo(AXIS, new Vector3f(dir).normalize()));
        matrices.scale(SCALE, SCALE, SCALE);
        float back = TIP - bury / SCALE;
        matrices.translate(-AXIS.x * back, -AXIS.y * back, -AXIS.z * back);
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.getItemRenderer().renderItem(blood ? BLOOD : NAIL, ModelTransformationMode.NONE, light, OverlayTexture.DEFAULT_UV,
                matrices, consumers, mc.world, 0);
        matrices.pop();
    }

    @Override
    public Identifier getTexture(NailEntity entity) { return SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE; }
}
