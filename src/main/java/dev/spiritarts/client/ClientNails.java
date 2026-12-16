package dev.spiritarts.client;

import dev.spiritarts.client.render.NailRenderer;
import dev.spiritarts.network.NailStuckPayload;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Nails lodged in mobs and players: they ride along with the body for a few seconds, then drop out. */
public final class ClientNails {
    public static final int STUCK_TICKS = 80;
    private static final int MAX_PER_ENTITY = 8;
    private static final List<Stuck> STUCK = new ArrayList<>();
    private static ClientWorld world;

    private record Stuck(int entityId, Vec3d local, Vec3d dir, boolean blood, long until) {}

    private ClientNails() {}

    public static void accept(NailStuckPayload p) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        if (mc.world != world) { STUCK.clear(); world = mc.world; }
        long count = STUCK.stream().filter(s -> s.entityId == p.entityId()).count();
        if (count >= MAX_PER_ENTITY) STUCK.stream().filter(s -> s.entityId == p.entityId()).findFirst().ifPresent(STUCK::remove);
        STUCK.add(new Stuck(p.entityId(), new Vec3d(p.x(), p.y(), p.z()), new Vec3d(p.dx(), p.dy(), p.dz()), p.blood(),
                mc.world.getTime() + STUCK_TICKS));
    }

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || STUCK.isEmpty() || ctx.consumers() == null) return;
        if (mc.world != world) { STUCK.clear(); return; }
        long now = mc.world.getTime();
        float td = ctx.tickCounter().getTickDelta(true);
        Vec3d cam = ctx.camera().getPos();
        var matrices = ctx.matrixStack();
        STUCK.removeIf(s -> {
            Entity e = mc.world.getEntityById(s.entityId);
            return now >= s.until || e == null || e.isRemoved() || (e instanceof LivingEntity l && l.isDead());
        });
        for (Stuck s : STUCK) {
            Entity e = mc.world.getEntityById(s.entityId);
            // The local player's own nails would sit inside the first-person camera.
            if (e == mc.player && mc.options.getPerspective().isFirstPerson()) continue;
            float bodyYaw = e instanceof LivingEntity l ? MathHelper.lerpAngleDegrees(td, l.prevBodyYaw, l.bodyYaw) : e.getYaw(td);
            double yaw = Math.toRadians(bodyYaw);
            double cos = Math.cos(yaw), sin = Math.sin(yaw);
            Vec3d pos = e.getLerpedPos(td).add(s.local.x * cos - s.local.z * sin, s.local.y, s.local.x * sin + s.local.z * cos);
            Vector3f dir = new Vector3f((float) (s.dir.x * cos - s.dir.z * sin), (float) s.dir.y, (float) (s.dir.x * sin + s.dir.z * cos));
            matrices.push();
            matrices.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
            NailRenderer.draw(matrices, ctx.consumers(), WorldRenderer.getLightmapCoordinates(mc.world, BlockPos.ofFloored(pos)),
                    dir, 0.12f, s.blood);
            matrices.pop();
        }
    }
}
