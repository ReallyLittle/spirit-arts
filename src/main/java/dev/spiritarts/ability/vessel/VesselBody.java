package dev.spiritarts.ability.vessel;

import dev.spiritarts.SpiritArts;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.Map;

/** Yuji's body: a bit faster, harder-hitting and higher-jumping than anyone else, while the technique is Vessel. */
public final class VesselBody {
    private VesselBody() {}

    private static final Identifier MOD = SpiritArts.id("vessel_body");
    private static final Map<RegistryEntry<EntityAttribute>, EntityAttributeModifier> BUFFS = Map.of(
            EntityAttributes.GENERIC_MOVEMENT_SPEED, new EntityAttributeModifier(MOD, 0.10, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
            EntityAttributes.GENERIC_ATTACK_DAMAGE, new EntityAttributeModifier(MOD, 2.0, EntityAttributeModifier.Operation.ADD_VALUE),
            EntityAttributes.GENERIC_JUMP_STRENGTH, new EntityAttributeModifier(MOD, 0.1, EntityAttributeModifier.Operation.ADD_VALUE));

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) return;
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) apply(p, Fingers.isVessel(p));
        });
    }

    static void apply(ServerPlayerEntity p, boolean on) {
        BUFFS.forEach((attr, mod) -> {
            EntityAttributeInstance i = p.getAttributeInstance(attr);
            if (i == null) return;
            if (on && !i.hasModifier(MOD)) i.addTemporaryModifier(mod);
            if (!on) i.removeModifier(MOD);
        });
    }
}
