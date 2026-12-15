package dev.spiritarts.technique;

import dev.spiritarts.SpiritConfig;
import dev.spiritarts.ability.AbilityText;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.ability.ToggleBehavior;
import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.data.TechniqueDefinition;
import dev.spiritarts.energy.SpiritData;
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
import java.util.List;

/** Server-side glue between player input, SE, cooldowns and abilities. */
public final class TechniqueManager {
    private TechniqueManager() {}

    /** The player's technique, or null if they have none or it no longer exists in the loaded datapacks. */
    @Nullable
    public static ResolvedTechnique techniqueOf(ServerPlayerEntity player) {
        return SpiritDefinitions.current().technique(SpiritEnergy.get(player).techniqueId());
    }

    public static void handleInput(ServerPlayerEntity player, AbilityInput input) {
        if (!player.isAlive() || player.isSpectator()) return;
        ResolvedTechnique technique = techniqueOf(player);
        if (technique == null) {
            actionBar(player, Text.translatable("message.spiritarts.no_technique"), Formatting.GRAY);
            return;
        }
        SpiritData data = SpiritEnergy.get(player);
        switch (input) {
            case CYCLE -> {
                data.setSelectedAbility(Math.floorMod(data.selectedAbility() + 1, TechniqueDefinition.ABILITY_COUNT));
                player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.4f, 1.6f);
            }
            case ACTIVATE -> activate(player, data, technique.ability(data.selectedAbility()));
            // Reality Domes arrive in Project 2.
            case ULTIMATE -> actionBar(player, Text.translatable("message.spiritarts.dome_unavailable"), Formatting.GRAY);
        }
        SpiritEnergy.sync(player);
    }

    private static void activate(ServerPlayerEntity player, SpiritData data, ResolvedAbility<?> ability) {
        Text name = AbilityText.ability(ability.id());
        if (ability.isToggle() && data.isToggleActive(ability.id())) {
            disableToggle(player, data, ability, true);
            return;
        }
        int cd = data.cooldown(ability.id());
        if (cd > 0) {
            actionBar(player, Text.translatable("message.spiritarts.cooldown", name,
                    String.format("%.1f", cd / 20f)), Formatting.GRAY);
            return;
        }
        float cost = ability.definition().seCost();
        boolean free = player.isCreative();
        if (!free && data.currentSe() < cost) {
            actionBar(player, Text.translatable("message.spiritarts.not_enough_se", Math.round(cost)), Formatting.RED);
            return;
        }
        if (!fire(ability, player, data)) return;

        if (!free) data.setCurrentSe(data.currentSe() - cost);
        if (ability.isToggle()) {
            SpiritToggles.set(data, ability.id(), true);
        } else {
            data.setCooldown(ability.id(), ability.definition().cooldownTicks());
        }
    }

    /** Called every server tick for every player, before the SE sync. */
    public static void tickPlayer(ServerPlayerEntity player, SpiritData data) {
        data.tickCooldowns();
        if (data.activeToggles().isEmpty()) return;

        for (Identifier id : new ArrayList<>(data.activeToggles())) {
            ResolvedAbility<?> toggle = SpiritDefinitions.current().ability(id);
            if (toggle == null || !toggle.isToggle()) { // removed by /reload
                SpiritToggles.set(data, id, false);
                continue;
            }
            if (!player.isAlive()) {
                disableToggle(player, data, toggle, true);
                continue;
            }
            float drain = toggle.definition().drainPerTick();
            if (!player.isCreative()) {
                if (data.currentSe() < drain) {
                    disableToggle(player, data, toggle, true);
                    actionBar(player, Text.translatable("message.spiritarts.toggle_depleted",
                            AbilityText.ability(toggle.id())), Formatting.RED);
                    continue;
                }
                data.setCurrentSe(data.currentSe() - drain);
            }
            tickToggle(toggle, player, data);
        }
    }

    public static void disableToggle(ServerPlayerEntity player, SpiritData data, ResolvedAbility<?> toggle,
                                     boolean startCooldown) {
        if (!data.isToggleActive(toggle.id())) return;
        SpiritToggles.set(data, toggle.id(), false);
        disableBehavior(toggle, player, data);
        if (startCooldown) data.setCooldown(toggle.id(), toggle.definition().cooldownTicks());
    }

    /** Shut down every running toggle (logout, death, technique swap). */
    public static void disableAllToggles(ServerPlayerEntity player, boolean startCooldown) {
        SpiritData data = SpiritEnergy.get(player);
        for (Identifier id : new ArrayList<>(data.activeToggles())) {
            ResolvedAbility<?> toggle = SpiritDefinitions.current().ability(id);
            if (toggle != null && toggle.isToggle()) disableToggle(player, data, toggle, startCooldown);
            else SpiritToggles.set(data, id, false);
        }
    }

    public static void setTechnique(ServerPlayerEntity player, Identifier techniqueId) {
        disableAllToggles(player, false);
        SpiritData data = SpiritEnergy.get(player);
        data.setTechniqueId(techniqueId);
        data.clearCooldowns();
        SpiritEnergy.sync(player);
    }

    /** First join: hand out a random registered technique (if enabled in config). Removed in Task 7. */
    public static void rollStartingTechnique(ServerPlayerEntity player) {
        SpiritData data = SpiritEnergy.get(player);
        if (data.techniqueRolled()) return;
        data.markTechniqueRolled();
        if (!SpiritConfig.AUTO_ASSIGN_TECHNIQUE || data.hasTechnique()) return;
        List<ResolvedTechnique> all = new ArrayList<>(SpiritDefinitions.current().techniques());
        if (all.isEmpty()) return;
        ResolvedTechnique pick = all.get(player.getRandom().nextInt(all.size()));
        setTechnique(player, pick.id());
        player.sendMessage(Text.translatable("message.spiritarts.technique_awakened", AbilityText.technique(pick.id()))
                .formatted(Formatting.LIGHT_PURPLE));
    }

    // ---- generic capture helpers ----
    private static <P> boolean fire(ResolvedAbility<P> a, ServerPlayerEntity player, SpiritData data) {
        return a.type().behavior().activate(player, data, a);
    }

    private static <P> void tickToggle(ResolvedAbility<P> a, ServerPlayerEntity player, SpiritData data) {
        ((ToggleBehavior<P>) a.type().behavior()).onTick(player, data, a);
    }

    private static <P> void disableBehavior(ResolvedAbility<P> a, ServerPlayerEntity player, SpiritData data) {
        ((ToggleBehavior<P>) a.type().behavior()).onDisable(player, data, a);
    }

    public static void actionBar(ServerPlayerEntity player, Text text, Formatting color) {
        player.sendMessage(text.copy().formatted(color), true);
    }
}
