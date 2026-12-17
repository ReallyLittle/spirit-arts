package dev.spiritarts.ability.soul;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.ability.ToggleBehavior;
import dev.spiritarts.energy.SpiritData;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleTypes;

import java.util.List;

/**
 * Mahito reshapes his own body (resized with Pehkui, Virtuoel, MIT). Turned on normally he grows: harder hits and more
 * reach, but slower and easier to hit. Sneak while turning it on to shrink instead: faster and harder to hit, with
 * weaker hits and less reach. It drains SE while on; press again to return to normal.
 */
public final class SelfTransfiguration implements ToggleBehavior<SoulParams.Shape> {
    private static final Identifier MOD = SpiritArts.id("self_transfiguration");
    private static final int GROW_TICKS = 10;

    public static final AbilityType<SoulParams.Shape> TYPE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("self_transfiguration"), SoulParams.Shape.CODEC, new SelfTransfiguration(),
            SoulParams.Shape::placeholders));

    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<SoulParams.Shape> a) {
        SoulParams.Shape p = a.params();
        boolean big = SoulRules.shape(caster.isSneaking()) == SoulRules.Shape.BIG;
        scale(caster, big ? p.bigScale() : p.smallScale());
        set(caster, EntityAttributes.GENERIC_ATTACK_DAMAGE, big ? p.bigDamage() : p.smallDamage(), true);
        set(caster, EntityAttributes.GENERIC_MOVEMENT_SPEED, big ? p.bigSpeed() : p.smallSpeed(), true);
        float reach = big ? p.bigReach() : p.smallReach();
        set(caster, EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE, reach, false);
        set(caster, EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE, reach, false);
        Allies.puff(caster);
        caster.getWorld().playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.ENTITY_ZOMBIE_VILLAGER_CURE,
                SoundCategory.PLAYERS, 0.6f, big ? 0.6f : 1.6f);
        return true;
    }

    @Override
    public void onTick(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<SoulParams.Shape> a) {}

    @Override
    public void onDisable(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<SoulParams.Shape> a) {
        reset(caster);
        Allies.puff(caster);
    }

    /** Back to normal: size and every changed attribute. Also used when the player joins, in case it was left on. */
    public static void reset(ServerPlayerEntity p) {
        scale(p, 1f);
        for (var attr : List.of(EntityAttributes.GENERIC_ATTACK_DAMAGE, EntityAttributes.GENERIC_MOVEMENT_SPEED,
                EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE, EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE)) {
            EntityAttributeInstance i = p.getAttributeInstance(attr);
            if (i != null) i.removeModifier(MOD);
        }
    }

    private static void scale(ServerPlayerEntity p, float s) {
        for (var type : List.of(ScaleTypes.HEIGHT, ScaleTypes.WIDTH)) {
            ScaleData d = type.getScaleData(p);
            d.setPersistence(false); // never saved: a restart or relog returns Mahito to normal
            d.setScaleTickDelay(GROW_TICKS);
            d.setTargetScale(s);
        }
    }

    private static void set(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attr, float value, boolean fraction) {
        EntityAttributeInstance i = p.getAttributeInstance(attr);
        if (i == null) return;
        i.removeModifier(MOD);
        if (value != 0) i.addTemporaryModifier(new EntityAttributeModifier(MOD, value, fraction
                ? EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : EntityAttributeModifier.Operation.ADD_VALUE));
    }

    public static void init() {}
}
