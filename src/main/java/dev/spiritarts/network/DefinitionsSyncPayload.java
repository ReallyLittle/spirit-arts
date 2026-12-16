package dev.spiritarts.network;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.data.BasicsDefinition;
import dev.spiritarts.data.SpiritDefinitions;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.List;

/** Server -> client: everything screens and tooltips need, with the server's numbers. */
public record DefinitionsSyncPayload(List<ClientInfo.Technique> techniques, List<ClientInfo.Ability> abilities,
                                     List<ClientInfo.Dome> domes, BasicsDefinition basics) implements CustomPayload {
    public static final Id<DefinitionsSyncPayload> ID = new Id<>(SpiritArts.id("definitions"));

    private static final Codec<DefinitionsSyncPayload> DATA_CODEC = RecordCodecBuilder.create(i -> i.group(
            ClientInfo.Technique.CODEC.listOf().fieldOf("techniques").forGetter(DefinitionsSyncPayload::techniques),
            ClientInfo.Ability.CODEC.listOf().fieldOf("abilities").forGetter(DefinitionsSyncPayload::abilities),
            ClientInfo.Dome.CODEC.listOf().fieldOf("domes").forGetter(DefinitionsSyncPayload::domes),
            BasicsDefinition.CODEC.fieldOf("basics").forGetter(DefinitionsSyncPayload::basics)
    ).apply(i, DefinitionsSyncPayload::new));

    public static final PacketCodec<ByteBuf, DefinitionsSyncPayload> CODEC = PacketCodecs.codec(DATA_CODEC);

    public static DefinitionsSyncPayload from(SpiritDefinitions defs) {
        List<ClientInfo.Technique> techniques = defs.techniques().stream().map(t -> new ClientInfo.Technique(
                t.id(), t.definition().icon(), t.definition().abilities(), t.domeId())).toList();
        List<ClientInfo.Ability> abilities = defs.abilities().stream().map(DefinitionsSyncPayload::info).toList();
        List<ClientInfo.Dome> domes = defs.domes().entrySet().stream().map(e -> {
            var d = e.getValue();
            return new ClientInfo.Dome(e.getKey(), d.icon(), d.seCostFraction(), d.radius(), d.maxDurationTicks(),
                    d.windupTicks(), d.wallHp(), d.refinement(), d.backlashPctPerHp());
        }).toList();
        return new DefinitionsSyncPayload(techniques, abilities, domes, defs.basics());
    }

    private static ClientInfo.Ability info(ResolvedAbility<?> a) {
        return new ClientInfo.Ability(a.id(), a.definition().icon(), a.definition().seCost(),
                a.definition().cooldownTicks(), a.definition().drainPerTick(), a.isToggle(), a.placeholders(),
                a.definition().requiresOffhand());
    }

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
