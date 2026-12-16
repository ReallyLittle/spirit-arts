package dev.spiritarts.client;

import dev.spiritarts.ability.spatial.InfinityField;
import dev.spiritarts.ability.spatial.InfinityRules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/** Predicts the Infinity shell for the local player, so walking into someone's Infinity doesn't rubber-band. */
public final class ClientInfinity {
    private ClientInfinity() {}

    private static int[] holders = new int[0];
    private static long updated;

    public static void set(int[] ids) {
        holders = ids;
        updated = System.currentTimeMillis();
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity me = client.player;
        if (me == null || client.world == null || holders.length == 0 || me.isCreative() || me.isSpectator()) return;
        if (System.currentTimeMillis() - updated > 2000) { holders = new int[0]; return; }
        for (int id : holders) {
            Entity h = client.world.getEntityById(id);
            if (h == null || h == me) continue;
            Vec3d v = InfinityRules.bodyVelocity(h.getPos(), me.getPos(), me.getWidth() * 0.5,
                    h.getY(), h.getY() + h.getHeight(), me.getY(), me.getY() + me.getHeight(),
                    me.getVelocity(), InfinityField.FIELD, InfinityField.SHELL);
            me.setVelocity(v);
        }
    }
}
