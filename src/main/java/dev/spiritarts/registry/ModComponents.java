package dev.spiritarts.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.SpiritArts;
import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Uuids;

import java.util.UUID;

/** Item data: whose blood a nail carries, and whose piece is pinned on the doll. */
public final class ModComponents {
    private ModComponents() {}

    /** A piece of someone: who, their name when it was taken, and when (world time). */
    public record Blood(UUID target, String name, long createdAt) {
        public static final Codec<Blood> CODEC = RecordCodecBuilder.create(i -> i.group(
                Uuids.CODEC.fieldOf("target").forGetter(Blood::target),
                Codec.STRING.fieldOf("name").forGetter(Blood::name),
                Codec.LONG.fieldOf("created_at").forGetter(Blood::createdAt)
        ).apply(i, Blood::new));
    }

    public static final ComponentType<Blood> BLOOD = register("blood");
    public static final ComponentType<Blood> PINNED = register("pinned");

    private static ComponentType<Blood> register(String name) {
        return Registry.register(Registries.DATA_COMPONENT_TYPE, SpiritArts.id(name),
                ComponentType.<Blood>builder().codec(Blood.CODEC).packetCodec(PacketCodecs.codec(Blood.CODEC)).build());
    }

    public static void init() {}
}
