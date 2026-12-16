package dev.spiritarts.client.screen;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.doll.DollHitBoxes;
import dev.spiritarts.ability.doll.DollRules;
import dev.spiritarts.network.DollPickPayload;
import dev.spiritarts.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.Optional;

/**
 * Resonance, inspect-style: the doll floats in front of you in 3D. Drag to spin it, scroll to zoom, click to drive the
 * nail in. Where it lands on the doll's body decides what the enemy feels.
 */
public class DollScreen extends Screen {
    private static final Identifier NAIL_CURSOR = SpiritArts.id("textures/item/nail.png");
    private static final Identifier SHEET = SpiritArts.id("textures/item/straw_doll_model.png");
    private static final int POP_TICKS = 6, LINGER_TICKS = 16, SHAKE_TICKS = 7;
    private static final int TIP_X = 11, TIP_Y = 12;

    private final String targets;
    private final boolean mass;
    private final ItemStack doll = new ItemStack(ModItems.STRAW_DOLL);
    private int age, pinAge;
    private boolean sent;
    private float yaw = -20, pitch = 8, zoom = 1, velYaw, velPitch;
    private boolean dragging;
    private double dragDist;
    private long lastFrame = System.nanoTime();
    private Vec3d pinPoint, pinDir; // model units

    public DollScreen(String targets, boolean mass) {
        super(Text.translatable("screen.spiritarts.doll"));
        this.targets = targets;
        this.mass = mass;
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    protected void init() {
        GLFW.glfwSetInputMode(client.getWindow().getHandle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
    }

    @Override
    public void removed() {
        GLFW.glfwSetInputMode(client.getWindow().getHandle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
    }

    @Override
    public void tick() {
        age++;
        if (sent) { if (++pinAge >= LINGER_TICKS) super.close(); }
        else if (age >= DollRules.PICK_TICKS) close();
    }

    // ---- where the doll is on screen ----

    private float pop(float delta) {
        float t = MathHelper.clamp((age + delta) / POP_TICKS, 0f, 1f);
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    /** Pixels per model unit. */
    private float unit(float delta) { return (height - 70) / 18f * zoom * (0.55f + 0.45f * pop(delta)); }

    private float shownYaw(float delta) { return yaw + 220f * (1f - pop(delta)); } // spins into view

    /** Model units (0-16) to screen, for picking and drawing the nail. */
    private Matrix4f modelMatrix(float delta, float shakeX, float shakeY) {
        float s = unit(delta);
        return new Matrix4f()
                .translate(width / 2f + shakeX, height / 2f + 10 + shakeY, 250)
                .scale(s, -s, s)
                .rotateX((float) Math.toRadians(pitch))
                .rotateY((float) Math.toRadians(shownYaw(delta)))
                .translate(-8, -8, -8);
    }

    // ---- drawing ----

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float fade = MathHelper.clamp((age + delta) / POP_TICKS, 0f, 1f);
        ctx.fillGradient(0, 0, width, height, ((int) (0xC8 * fade) << 24) | 0x0A0606, ((int) (0xE8 * fade) << 24) | 0x020101);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        spin();
        float shake = sent && pinAge < SHAKE_TICKS ? (SHAKE_TICKS - pinAge - delta) / SHAKE_TICKS * 4f : 0f;
        float sx = shake > 0 ? (float) (Math.random() - 0.5) * 2 * shake : 0;
        float sy = shake > 0 ? (float) (Math.random() - 0.5) * 2 * shake : 0;

        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(width / 2f + sx, height / 2f + 10 + sy, 250);
        float s = unit(delta) * 16;
        m.scale(s, -s, s);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(shownYaw(delta)));
        client.getItemRenderer().renderItem(doll, ModelTransformationMode.NONE, LightmapTextureManager.MAX_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV, m, ctx.getVertexConsumers(), client.world, 0);
        if (pinPoint != null) {
            m.scale(1 / 16f, 1 / 16f, 1 / 16f);
            m.translate(-8, -8, -8);
            drawNail(m, ctx.getVertexConsumers().getBuffer(RenderLayer.getEntityCutoutNoCull(SHEET)), delta);
        }
        ctx.draw();
        m.pop();

        Text title = Text.translatable(mass ? "screen.spiritarts.doll.mass" : "screen.spiritarts.doll.title", targets)
                .formatted(Formatting.RED, Formatting.BOLD);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFFFFFFF);
        if (!sent) {
            float left = 1f - Math.min(1f, (age + delta) / DollRules.PICK_TICKS);
            int bw = 100, bx = width / 2 - bw / 2, by = 27;
            ctx.fill(bx, by, bx + bw, by + 3, 0xFF2A1A10);
            ctx.fill(bx, by, bx + Math.round(bw * left), by + 3, left < 0.25f && age % 4 < 2 ? 0xFFFF7060 : 0xFFD94A3A);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.spiritarts.doll.hint").formatted(Formatting.GRAY),
                    width / 2, height - 16, 0xFFAAAAAA);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(0, 0, 600);
            ctx.drawTexture(NAIL_CURSOR, mouseX - TIP_X * 2, mouseY - TIP_Y * 2, 0, 0, 32, 32, 32, 32);
            ctx.getMatrices().pop();
        }
    }

    /** Lets go of a spin smoothly instead of stopping dead. */
    private void spin() {
        long now = System.nanoTime();
        float frames = Math.min(5f, (now - lastFrame) / 1e9f * 60f);
        lastFrame = now;
        if (dragging) return;
        yaw += velYaw * frames;
        pitch = MathHelper.clamp(pitch + velPitch * frames, -80, 80);
        float keep = (float) Math.pow(0.88, frames);
        velYaw *= keep;
        velPitch *= keep;
    }

    /** The nail, sticking out of the doll along the line it was driven in, slammed home over a few frames. */
    private void drawNail(MatrixStack m, VertexConsumer vc, float delta) {
        Vec3d d = pinDir.normalize();
        Vec3d helper = Math.abs(d.y) < 0.9 ? new Vec3d(0, 1, 0) : new Vec3d(1, 0, 0);
        Vec3d u = d.crossProduct(helper).normalize(), v = d.crossProduct(u).normalize();
        float slam = 1f - MathHelper.clamp((pinAge + delta) / 3f, 0f, 1f);
        Vec3d base = pinPoint.subtract(d.multiply(slam * 3)); // starts pulled back, then driven in
        drawBar(m, vc, base.add(d.multiply(1.4)), base.subtract(d.multiply(2.6)), u, v, 0.32, 0.5f, 0.5f);
        drawBar(m, vc, base.subtract(d.multiply(2.6)), base.subtract(d.multiply(3.0)), u, v, 0.85, 0.875f, 0.5f);
    }

    /** A square bar from {@code a} to {@code b}, half-width {@code r}, textured from a 2×2 patch of the sheet. */
    private static void drawBar(MatrixStack m, VertexConsumer vc, Vec3d a, Vec3d b, Vec3d u, Vec3d v, double r, float tu, float tv) {
        Vec3d[] c = new Vec3d[8];
        for (int i = 0; i < 8; i++) {
            Vec3d end = i < 4 ? a : b;
            double su = (i & 1) == 0 ? -r : r, sv = (i & 2) == 0 ? -r : r;
            c[i] = end.add(u.multiply(su)).add(v.multiply(sv));
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        MatrixStack.Entry e = m.peek();
        for (int[] f : faces) {
            Vec3d n = c[f[1]].subtract(c[f[0]]).crossProduct(c[f[3]].subtract(c[f[0]])).normalize();
            float[][] uv = {{tu, tv}, {tu + 0.125f, tv}, {tu + 0.125f, tv + 0.125f}, {tu, tv + 0.125f}};
            for (int k = 0; k < 4; k++) {
                Vec3d p = c[f[k]];
                vc.vertex(e, (float) p.x, (float) p.y, (float) p.z).color(0xFFFFFFFF).texture(uv[k][0], uv[k][1])
                        .overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                        .normal(e, (float) n.x, (float) n.y, (float) n.z);
            }
        }
    }

    // ---- input ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (sent) return true;
        dragging = true;
        dragDist = 0;
        velYaw = velPitch = 0;
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (sent) return true;
        dragDist += Math.abs(dx) + Math.abs(dy);
        velYaw = (float) dx * 0.8f;
        velPitch = (float) dy * 0.8f;
        yaw += velYaw;
        pitch = MathHelper.clamp(pitch + velPitch, -80, 80);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        if (!sent && dragDist < 4 && button == 0) tryPin(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double h, double v) {
        zoom = MathHelper.clamp(zoom + (float) v * 0.1f, 0.7f, 1.8f);
        return true;
    }

    private void tryPin(double mouseX, double mouseY) {
        Matrix4f inv = modelMatrix(1f, 0, 0).invert();
        Vector3f near = inv.transformPosition(new Vector3f((float) mouseX, (float) mouseY, 1000));
        Vector3f far = inv.transformPosition(new Vector3f((float) mouseX, (float) mouseY, -1000));
        Vec3d origin = new Vec3d(near.x, near.y, near.z);
        Vec3d dir = new Vec3d(far.x - near.x, far.y - near.y, far.z - near.z);
        Optional<DollHitBoxes.Hit> hit = DollHitBoxes.raycast(origin, dir);
        if (hit.isEmpty()) return;
        sent = true;
        velYaw = velPitch = 0;
        pinPoint = hit.get().point();
        pinDir = dir;
        ClientPlayNetworking.send(new DollPickPayload(hit.get().part().ordinal()));
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_ANVIL_LAND, 1.8f, 0.6f));
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_GRASS_BREAK, 0.7f, 0.9f));
    }

    @Override
    public void close() {
        if (!sent) { sent = true; ClientPlayNetworking.send(new DollPickPayload(-1)); }
        super.close();
    }
}
