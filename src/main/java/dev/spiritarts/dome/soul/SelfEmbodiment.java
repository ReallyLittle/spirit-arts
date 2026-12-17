package dev.spiritarts.dome.soul;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.soul.Allies;
import dev.spiritarts.ability.soul.SoulRules;
import dev.spiritarts.dome.ActiveDome;
import dev.spiritarts.dome.DomeBehavior;
import dev.spiritarts.dome.DomeType;
import dev.spiritarts.dome.DomeTypes;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Self-Embodiment of Perfection (Mahito's domain): the sure-hit is his touch on the soul. Everyone trapped takes soul
 * damage through armour, and their max health shrinks the longer they stay; it returns a while after the last hit.
 */
public final class SelfEmbodiment implements DomeBehavior<SelfEmbodimentParams> {
    public static final DomeType<SelfEmbodimentParams> TYPE = DomeTypes.register(new DomeType<>(
            SpiritArts.id("self_embodiment_of_perfection"), SelfEmbodimentParams.CODEC, new SelfEmbodiment()));

    private static final Identifier WOUND = SpiritArts.id("soul_wound");
    private record Wound(long lastHit, int restoreTicks) {}
    private static final Map<UUID, Wound> WOUNDS = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(SelfEmbodiment::heal);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> WOUNDS.clear());
    }

    @Override
    public void applySureHit(ActiveDome dome, LivingEntity victim, SelfEmbodimentParams p) {
        ServerWorld world = (ServerWorld) victim.getWorld();
        int t = dome.exposures().getOrDefault(victim.getUuid(), 0);
        if (SoulRules.soulDamageDue(t, p.intervalTicks())) {
            Entity owner = world.getEntity(dome.owner());
            victim.damage(owner != null ? world.getDamageSources().indirectMagic(owner, owner) : world.getDamageSources().magic(), p.damage());
        }
        EntityAttributeInstance max = victim.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (max == null) return;
        float lost = SoulRules.maxHealthLost(t, p.stepTicks(), (float) max.getBaseValue(), p.floor());
        max.removeModifier(WOUND);
        if (lost > 0) max.addTemporaryModifier(new EntityAttributeModifier(WOUND, -lost, EntityAttributeModifier.Operation.ADD_VALUE));
        if (victim.getHealth() > victim.getMaxHealth()) victim.setHealth(victim.getMaxHealth());
        WOUNDS.put(victim.getUuid(), new Wound(world.getServer().getOverworld().getTime(), p.restoreTicks()));
    }

    @Override
    public boolean spares(ActiveDome dome, LivingEntity victim, SelfEmbodimentParams p) {
        return Allies.isAllyOf(victim, dome.owner());
    }

    private static void heal(MinecraftServer server) {
        if (WOUNDS.isEmpty()) return;
        long now = server.getOverworld().getTime();
        for (Iterator<Map.Entry<UUID, Wound>> it = WOUNDS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (!SoulRules.restoreDue(now, e.getValue().lastHit(), e.getValue().restoreTicks())) continue;
            it.remove();
            for (ServerWorld w : server.getWorlds()) {
                if (w.getEntity(e.getKey()) instanceof LivingEntity l) {
                    EntityAttributeInstance max = l.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
                    if (max != null) max.removeModifier(WOUND);
                    break;
                }
            }
        }
    }
}
