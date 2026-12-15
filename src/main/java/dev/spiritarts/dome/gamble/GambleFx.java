package dev.spiritarts.dome.gamble;

import dev.spiritarts.registry.ModSounds;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworkExplosionComponent;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.*;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/**
 * The show around Idle Death Gamble: a giant board of numbers floating in the dome, and the jackpot celebration —
 * fireworks, a title on everyone's screen, and a shockwave.
 */
public final class GambleFx {
    public static final String TAG = "spiritarts_fx";
    private static final int[] COLOURS = {0x55FF55, 0xFF5555, 0xFFAA00, 0xFF66CC};

    private static final Map<UUID, Entity> BOARDS = new HashMap<>();
    private static final Map<Entity, Integer> EXPIRY = new HashMap<>();
    private static boolean spawning;

    private GambleFx() {}

    /** Replaces the board above the dome's centre with {@code text}. */
    public static void board(ServerWorld world, UUID domeId, Vec3d center, int radius, Text text, int lifeTicks) {
        Entity old = BOARDS.remove(domeId);
        if (old != null) { EXPIRY.remove(old); old.discard(); }
        Vec3d at = center.add(0, Math.min(radius * 0.55, 10), 0);
        NbtCompound n = new NbtCompound();
        n.putString("id", "minecraft:text_display");
        n.putString("text", Text.Serialization.toJsonString(text, world.getRegistryManager()));
        n.putString("billboard", "center");
        n.putString("alignment", "center");
        n.putInt("line_width", 400);
        n.putInt("background", 0x70100818);
        n.putBoolean("shadow", true);
        n.putFloat("view_range", 4f);
        NbtCompound b = new NbtCompound();
        b.putInt("sky", 15);
        b.putInt("block", 15);
        n.put("brightness", b);
        NbtCompound tf = new NbtCompound();
        tf.put("left_rotation", floats(0, 0, 0, 1));
        tf.put("right_rotation", floats(0, 0, 0, 1));
        tf.put("translation", floats(0, 0, 0));
        tf.put("scale", floats(5, 5, 5));
        n.put("transformation", tf);
        NbtList tags = new NbtList();
        tags.add(NbtString.of(TAG));
        n.put("Tags", tags);
        NbtList pos = new NbtList();
        pos.add(NbtDouble.of(at.x)); pos.add(NbtDouble.of(at.y)); pos.add(NbtDouble.of(at.z));
        n.put("Pos", pos);
        spawning = true;
        try {
            Entity e = EntityType.loadEntityWithPassengers(n, world, x -> x);
            if (e != null && world.spawnEntity(e)) {
                BOARDS.put(domeId, e);
                EXPIRY.put(e, lifeTicks);
            }
        } finally {
            spawning = false;
        }
    }

    /** "3 3 5" in the spin's colour, and the reach scenario underneath. */
    public static Text spinText(GambleMachine.Spin s, boolean revealed) {
        Formatting colour = switch (s.colour()) {
            case GREEN -> Formatting.GREEN; case RED -> Formatting.RED; case GOLD -> Formatting.GOLD;
            case RAINBOW -> Formatting.LIGHT_PURPLE;
        };
        String digits = revealed ? s.a() + "  " + s.b() + "  " + s.c() : "?  ?  ?";
        var t = Text.literal(digits).formatted(colour, Formatting.BOLD);
        if (s.riichi() != GambleMachine.Riichi.NONE) {
            t.append(Text.literal("\n")).append(Text.translatable("hud.spiritarts.gamble.riichi."
                    + s.riichi().name().toLowerCase()).formatted(Formatting.YELLOW));
        }
        return t;
    }

    public static void forgetBoard(UUID domeId, int lingerTicks) {
        Entity e = BOARDS.remove(domeId);
        if (e != null) EXPIRY.put(e, lingerTicks);
    }

    public static void tick(MinecraftServer server) {
        for (Iterator<Map.Entry<Entity, Integer>> it = EXPIRY.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Entity, Integer> e = it.next();
            if (e.getValue() <= 0 || e.getKey().isRemoved()) {
                e.getKey().discard();
                BOARDS.values().remove(e.getKey());
                it.remove();
            } else {
                e.setValue(e.getValue() - 1);
            }
        }
    }

    /** Three of a kind: fireworks, a title for everyone watching, and every trapped enemy blown back. */
    public static void jackpot(ServerPlayerEntity owner, UUID domeId, Vec3d center, int radius, int digit,
                               List<ServerPlayerEntity> watchers, List<LivingEntity> trapped) {
        ServerWorld world = owner.getServerWorld();
        Text title = Text.translatable("hud.spiritarts.gamble.jackpot").formatted(Formatting.GOLD, Formatting.BOLD);
        Text sub = Text.literal(digit + " " + digit + " " + digit).formatted(Formatting.YELLOW, Formatting.BOLD)
                .append(Text.literal("  ").append(Text.translatable(digit % 2 == 1
                        ? "hud.spiritarts.gamble.mode.higher_odds" : "hud.spiritarts.gamble.mode.faster_spins")
                        .formatted(Formatting.WHITE)));
        Set<ServerPlayerEntity> audience = new HashSet<>(watchers);
        for (ServerPlayerEntity p : world.getPlayers()) if (p.getPos().distanceTo(center) < radius * 2.5) audience.add(p);
        for (ServerPlayerEntity p : audience) {
            p.networkHandler.sendPacket(new TitleFadeS2CPacket(4, 50, 20));
            p.networkHandler.sendPacket(new SubtitleS2CPacket(sub));
            p.networkHandler.sendPacket(new TitleS2CPacket(title));
        }
        board(world, domeId, center, radius,
                Text.literal(digit + "  " + digit + "  " + digit + "\n").formatted(Formatting.GOLD, Formatting.BOLD)
                        .append(title.copy()), 80);
        // Fireworks all round.
        Random r = new Random();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            double d = 3 + r.nextDouble() * Math.max(3, radius * 0.5);
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            FireworkExplosionComponent.Type type = i % 3 == 0 ? FireworkExplosionComponent.Type.LARGE_BALL
                    : i % 3 == 1 ? FireworkExplosionComponent.Type.BURST : FireworkExplosionComponent.Type.STAR;
            rocket.set(DataComponentTypes.FIREWORKS, new FireworksComponent(1 + i % 2, List.of(new FireworkExplosionComponent(
                    type, IntList.of(COLOURS[i % 4], 0xFFFFFF), IntList.of(0xFFE27A), true, true))));
            world.spawnEntity(new FireworkRocketEntity(world, center.x + Math.cos(a) * d, center.y, center.z + Math.sin(a) * d, rocket));
        }
        // Shockwave.
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1, center.z, 1, 0, 0, 0, 0);
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            world.spawnParticles(ParticleTypes.FIREWORK, center.x + Math.cos(a) * 2, center.y + 0.5, center.z + Math.sin(a) * 2,
                    0, Math.cos(a), 0.05, Math.sin(a), 0.8);
        }
        for (LivingEntity v : trapped) {
            v.takeKnockback(1.8, owner.getX() - v.getX(), owner.getZ() - v.getZ());
            v.velocityModified = true;
        }
        world.playSound(null, center.x, center.y, center.z, ModSounds.JACKPOT, SoundCategory.PLAYERS, 4f, 1f);
    }

    private static NbtList floats(float... v) {
        NbtList l = new NbtList();
        for (float f : v) l.add(NbtFloat.of(f));
        return l;
    }

    /** Removes boards left behind by a crash or a server stop. */
    public static void cleanUp(Entity e) {
        if (!spawning && e.getCommandTags().contains(TAG) && !EXPIRY.containsKey(e)) e.discard();
    }

    public static void clearAll() {
        EXPIRY.keySet().forEach(Entity::discard);
        EXPIRY.clear();
        BOARDS.clear();
    }
}
