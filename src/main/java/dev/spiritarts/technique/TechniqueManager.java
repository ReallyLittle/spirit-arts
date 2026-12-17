package dev.spiritarts.technique;

import dev.spiritarts.ability.AbilityText;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.ability.ToggleBehavior;
import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.data.TechniqueDefinition;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.dome.DomeCasting;
import dev.spiritarts.registry.ModEffects;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.energy.SpiritToggles;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;

/** Server-side glue between player input, SE, cooldowns and abilities. */
public final class TechniqueManager {
    private TechniqueManager() {}

    /** The player's technique, or null if they have none or it no longer exists in the loaded datapacks. */
    @Nullable
    public static ResolvedTechnique techniqueOf(ServerPlayerEntity player) {
        return SpiritDefinitions.current().technique(SpiritEnergy.get(player).techniqueId());
    }

    public static void handleInput(ServerPlayerEntity player, AbilityInput input) {
        if (!player.isAlive() || player.isSpectator() || PickerManager.isPicking(player)) return;
        if (player.hasStatusEffect(ModEffects.OVERLOADED) || dev.spiritarts.dome.gamble.Standoff.frozen(player)) { // Sensory Void: no techniques either
            deny(player);
            return;
        }
        ResolvedTechnique technique = techniqueOf(player);
        if (technique == null) {
            deny(player);
            return;
        }
        SpiritData data = SpiritEnergy.get(player);
        switch (input) {
            case CYCLE -> {
                data.setSelectedAbility(dev.spiritarts.ability.doll.OffhandLock.nextUsable(data.selectedAbility(), usableAbilities(player, technique)));
                player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.4f, 1.6f);
            }
            case ACTIVATE -> {
                if (data.burnoutTicks() > 0 || data.strained()) deny(player); // Burnout / Strained // Burnout: the technique is overheated
                else if (!usable(player, technique.ability(data.selectedAbility()))) deny(player); // needs the other off-hand item
                else activate(player, data, technique.ability(data.selectedAbility()));
            }
            case ULTIMATE -> {
                if (data.strained()) deny(player);
                else if (technique.dome() != null) DomeCasting.press(player);
                else if (!data.domeUnlocked() || data.burnoutTicks() > 0) deny(player);
                else if (!usable(player, technique.ultimateAbility())) deny(player);
                else activate(player, data, technique.ultimateAbility());
            }
        }
        SpiritEnergy.sync(player);
    }

    /** Can this ability be used with what's in the off hand right now ({@code requires_offhand})? */
    public static boolean usable(ServerPlayerEntity player, ResolvedAbility<?> ability) {
        return ability == null || dev.spiritarts.ability.doll.OffhandLock.usable(ability.definition().requiresOffhand(),
                dev.spiritarts.ability.doll.OffhandLock.offhandId(player));
    }

    public static java.util.List<Boolean> usableAbilities(ServerPlayerEntity player, ResolvedTechnique technique) {
        return technique.abilities().stream().map(a -> usable(player, a)).toList();
    }

    private static void activate(ServerPlayerEntity player, SpiritData data, ResolvedAbility<?> ability) {
        int needs = ability.definition().fingers();
        if (needs > 0 && dev.spiritarts.ability.vessel.Fingers.get(player) < needs) {
            actionBar(player, Text.translatable("message.spiritarts.vessel.locked", needs), Formatting.DARK_RED);
            deny(player);
            return;
        }
        if (ability.isToggle() && data.isToggleActive(ability.id())) {
            disableToggle(player, data, ability, true);
            return;
        }
        int cd = data.cooldown(ability.id());
        if (cd > 0) { // the HUD slot shows the cooldown
            deny(player);
            return;
        }
        float cost = seCost(ability, player);
        float strain = strainGain(ability, player);
        boolean free = player.isCreative();
        if (!free && data.currentSe() < cost) { // the HUD pips show the shortfall
            deny(player);
            return;
        }
        if (!fire(ability, player, data)) return;

        if (!free) data.setCurrentSe(data.currentSe() - cost);
        if (strain > 0) dev.spiritarts.ability.spatial.Strain.add(player, strain);
        if (ability.isToggle()) {
            SpiritToggles.set(data, ability.id(), true);
            data.rememberToggle(ability);
        } else {
            data.setCooldown(ability.id(), dev.spiritarts.dome.gamble.GlassCannon.cooldown(
                    ability.definition().cooldownTicks(), dev.spiritarts.dome.gamble.Fever.active(player)));
        }
    }

    /** Called every server tick for every player, before the SE sync. */
    public static void tickPlayer(ServerPlayerEntity player, SpiritData data) {
        data.tickCooldowns();
        data.tickBurnout();
        dev.spiritarts.ability.spatial.Strain.tick(player, data);
        if (data.activeToggles().isEmpty()) return;
        reconcileToggles(player, data, SpiritDefinitions.current());

        for (Identifier id : new ArrayList<>(data.activeToggles())) {
            ResolvedAbility<?> toggle = SpiritDefinitions.current().ability(id);
            if (toggle == null) continue;
            if (!player.isAlive()) {
                disableToggle(player, data, toggle, true);
                continue;
            }
            float drain = toggle.definition().drainPerTick();
            if (!player.isCreative()) {
                if (data.currentSe() < drain) {
                    disableToggle(player, data, toggle, true); // plays its own "off" sound
                    continue;
                }
                data.setCurrentSe(data.currentSe() - drain);
            }
            tickToggle(toggle, player, data);
        }
    }

    /**
     * Brings running toggles in line with freshly loaded definitions. One that /reload removed (or turned into a
     * non-toggle) is shut down with the instance it was started with, so its effects are released; the rest pick up
     * their new numbers.
     */
    public static void reconcileToggles(@Nullable ServerPlayerEntity player, SpiritData data, SpiritDefinitions defs) {
        for (Identifier id : new ArrayList<>(data.activeToggles())) {
            ResolvedAbility<?> current = defs.ability(id);
            if (current != null && current.isToggle()) {
                data.rememberToggle(current);
                continue;
            }
            ResolvedAbility<?> old = data.liveToggle(id);
            SpiritToggles.set(data, id, false);
            data.forgetToggle(id);
            if (old != null && old.isToggle()) disableBehavior(old, player, data);
        }
    }

    public static void disableToggle(ServerPlayerEntity player, SpiritData data, ResolvedAbility<?> toggle,
                                     boolean startCooldown) {
        if (!data.isToggleActive(toggle.id())) return;
        SpiritToggles.set(data, toggle.id(), false);
        data.forgetToggle(toggle.id());
        disableBehavior(toggle, player, data);
        if (startCooldown) data.setCooldown(toggle.id(), toggle.definition().cooldownTicks());
    }

    /** Shut down every running toggle (logout, death, technique swap). */
    public static void disableAllToggles(ServerPlayerEntity player, boolean startCooldown) {
        SpiritData data = SpiritEnergy.get(player);
        for (Identifier id : new ArrayList<>(data.activeToggles())) {
            ResolvedAbility<?> toggle = SpiritDefinitions.current().ability(id);
            if (toggle == null || !toggle.isToggle()) toggle = data.liveToggle(id);
            if (toggle != null && toggle.isToggle()) disableToggle(player, data, toggle, startCooldown);
            else SpiritToggles.set(data, id, false);
        }
    }

    public static void setTechnique(ServerPlayerEntity player, Identifier techniqueId) {
        disableAllToggles(player, false);
        SpiritData data = SpiritEnergy.get(player);
        data.setTechniqueId(techniqueId);
        Claims.get(player.getServer()).set(player.getUuid(), player.getGameProfile().getName(),
                techniqueId.equals(SpiritData.NO_TECHNIQUE) ? null : techniqueId.toString());
        data.clearCooldowns();
        PickerManager.releaseIfResolved(player); // e.g. an admin set the technique while the picker was open
        SpiritEnergy.sync(player);
    }

    // ---- generic capture helpers ----
    private static <P> float seCost(ResolvedAbility<P> a, ServerPlayerEntity player) {
        return a.type().behavior().seCost(player, a);
    }

    private static <P> float strainGain(ResolvedAbility<P> a, ServerPlayerEntity player) {
        return a.type().behavior().strainGain(player, a);
    }

    private static <P> boolean fire(ResolvedAbility<P> a, ServerPlayerEntity player, SpiritData data) {
        return a.type().behavior().activate(player, data, a);
    }

    private static <P> void tickToggle(ResolvedAbility<P> a, ServerPlayerEntity player, SpiritData data) {
        ((ToggleBehavior<P>) a.type().behavior()).onTick(player, data, a);
    }

    private static <P> void disableBehavior(ResolvedAbility<P> a, ServerPlayerEntity player, SpiritData data) {
        ((ToggleBehavior<P>) a.type().behavior()).onDisable(player, data, a);
    }

    /** A soft "can't do that" click instead of action-bar text, which would cover the HUD's ability slots. */
    private static void deny(ServerPlayerEntity player) {
        player.playSoundToPlayer(SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.4f, 1.6f);
    }

    public static void actionBar(ServerPlayerEntity player, Text text, Formatting color) {
        player.sendMessage(text.copy().formatted(color), true);
    }
}
