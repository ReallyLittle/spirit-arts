package dev.spiritarts.dome;

import dev.spiritarts.network.DomeViewPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;

/** Tells each player which domes are near them, and whether they are inside each one. */
public final class DomeViews {
    private static final int INTERVAL = 5;
    private static final double RANGE = 128;

    private DomeViews() {}

    public static void init() {
        DomeManager.onChange = (server, dome) -> sendAll(server);
    }

    public static void tick(MinecraftServer server) {
        if (server.getTicks() % INTERVAL == 0) sendAll(server);
    }

    public static void sendAll(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) send(p);
    }

    public static void send(ServerPlayerEntity p) {
        List<DomeViewPayload.View> views = new ArrayList<>();
        for (ActiveDome d : DomeManager.all()) {
            if (d.nested() || d.world() != p.getServerWorld().getRegistryKey()) continue; // the outer wall is drawn
            if (d.center().distanceTo(p.getPos()) > RANGE + d.radius()) continue;
            boolean inside = DomeManager.isInside(d, p)
                    || DomeManager.all().stream().anyMatch(n -> n.nested() && n.clashWith() == d && DomeManager.isInside(n, p));
            float own = 0f, other = 0f;
            ActiveDome mine = DomeManager.activeOf(p).orElse(null);
            if (mine != null && mine.clashWith() != null && (mine == d || mine.clashWith() == d)) {
                own = Math.max(0.01f, mine.clashStrength());
                other = Math.max(0.01f, mine.clashWith().clashStrength());
            }
            views.add(new DomeViewPayload.View(d.id(), d.definition().type(), d.center(), d.radius(), inside, own, other));
        }
        ServerPlayNetworking.send(p, new DomeViewPayload(views));
    }
}
