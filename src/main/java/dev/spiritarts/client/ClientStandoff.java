package dev.spiritarts.client;

import dev.spiritarts.dome.gamble.Standoff;
import dev.spiritarts.dome.gamble.StandoffRules;
import dev.spiritarts.dome.gamble.TrainModel;
import dev.spiritarts.network.GambleArenaPayload;
import dev.spiritarts.registry.ModSounds;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.dimension.DimensionType;

/**
 * The Idle Death Gamble standoff on the client: the arena glows white (fog, sky and hand handled by mixins), your
 * controls are frozen, and two trains rush past on either side, drawn here every frame so they stay smooth.
 */
public final class ClientStandoff {
    private static final RegistryKey<DimensionType> ARENA = RegistryKey.of(RegistryKeys.DIMENSION_TYPE, Standoff.ARENA_TYPE);
    private static final double CAR_LENGTH = 7.2;

    private static boolean active, mine;
    private static String casterName = "";
    private static long startMs;
    private static int ticks;
    private static final double[] lastX = {Double.NaN, Double.NaN};

    private ClientStandoff() {}

    static void receive(GambleArenaPayload p) {
        active = p.active();
        mine = p.mine();
        if (p.active()) {
            casterName = p.casterName();
            startMs = Util.getMeasuringTimeMs();
            ticks = 0;
            lastX[0] = lastX[1] = Double.NaN;
        }
    }

    static void tick(MinecraftClient client) { if (active) ticks++; }

    static void reset() { active = false; casterName = ""; }

    /** You are in a standoff right now: nothing you press does anything. */
    public static boolean active() { return active; }

    public static boolean mine() { return mine; }

    public static String casterName() { return casterName; }

    /** Ticks since the standoff began (for the rules card). */
    public static int ticks() { return ticks; }

    /** The world you're in is a gamble arena: everything glows white. */
    public static boolean inArena() {
        ClientWorld w = MinecraftClient.getInstance().world;
        return w != null && w.getDimensionEntry().matchesKey(ARENA);
    }

    static void render(WorldRenderContext ctx) {
        if (!inArena() || ctx.consumers() == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        double seconds = (Util.getMeasuringTimeMs() - startMs) / 1000.0;
        Vec3d cam = ctx.camera().getPos();
        MatrixStack stack = ctx.matrixStack() != null ? ctx.matrixStack() : new MatrixStack();
        for (int lane = 0; lane < 2; lane++) {
            boolean forward = lane == 0;
            double nose = StandoffRules.trainX(seconds, forward);
            double z = forward ? StandoffRules.LANE : -StandoffRules.LANE;
            whoosh(mc, lane, nose, cam.x);
            stack.push();
            stack.translate(nose - cam.x, StandoffRules.CENTER_Y - cam.y, z - cam.z);
            stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(forward ? 90 : -90)); // local +z = travel
            for (int car = 0; car < 2; car++) {
                stack.push();
                stack.translate(0, 0, -car * CAR_LENGTH);
                for (TrainModel.Part part : TrainModel.CAR) drawPart(mc, ctx, stack, part);
                stack.pop();
            }
            stack.pop();
        }
    }

    private static void drawPart(MinecraftClient mc, WorldRenderContext ctx, MatrixStack stack, TrainModel.Part p) {
        BlockState state = Registries.BLOCK.get(Identifier.of(p.block())).getDefaultState();
        stack.push();
        stack.translate(p.ox(), p.oy(), p.oz());
        stack.scale(p.sx(), p.sy(), p.sz());
        mc.getBlockRenderManager().renderBlockAsEntity(state, stack, ctx.consumers(),
                LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
        stack.pop();
    }

    /** A rush of air as a train's nose passes you. */
    private static void whoosh(MinecraftClient mc, int lane, double nose, double camX) {
        double before = lastX[lane];
        lastX[lane] = nose;
        if (Double.isNaN(before) || Math.abs(nose - before) > StandoffRules.TRAIN_HALF_RUN) return; // looped round
        if (Math.signum(before - camX) != Math.signum(nose - camX)) {
            mc.getSoundManager().play(PositionedSoundInstance.master(ModSounds.TRAIN_RUSH, 1.3f, 0.6f));
        }
    }
}
