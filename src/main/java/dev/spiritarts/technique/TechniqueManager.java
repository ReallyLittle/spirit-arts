package dev.spiritarts.technique;

import dev.spiritarts.SpiritConfig;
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

    @Nullable
    public static InnateTechnique techniqueOf(ServerPlayerEntity player) {
        return TechniqueRegistry.get(SpiritEnergy.get(player).techniqueId());
    }

    public static void handleInput(ServerPlayerEntity player, AbilityInput input) {
        if (!player.isAlive() || player.isSpectator()) return;
        InnateTechnique technique = techniqueOf(player);
        if (technique == null) {
            actionBar(player, Text.translatable("message.spiritarts.no_technique"), Formatting.GRAY);
            return;
        }
        SpiritData data = SpiritEnergy.get(player);
        switch (input) {
            case CYCLE -> {
                data.setSelectedAbility(Math.floorMod(data.selectedAbility() + 1, InnateTechnique.ABILITY_COUNT));
                player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.4f, 1.6f);
            }
            case ACTIVATE -> activate(player, data, technique.ability(data.selectedAbility()));
            case ULTIMATE -> ultimate(player, data, technique);
        }
        SpiritEnergy.sync(player);
    }

    private static void activate(ServerPlayerEntity player, SpiritData data, Ability ability) {
        if (ability instanceof ToggleAbility toggle && data.isToggleActive(toggle.id())) {
            disableToggle(player, data, toggle, true);
            return;
        }
        int cd = data.cooldown(ability.id());
        if (cd > 0) {
            actionBar(player, Text.translatable("message.spiritarts.cooldown", ability.name(),
                    String.format("%.1f", cd / 20f)), Formatting.GRAY);
            return;
        }
        boolean free = player.isCreative();
        if (!free && data.currentSe() < ability.seCost()) {
            actionBar(player, Text.translatable("message.spiritarts.not_enough_se", Math.round(ability.seCost())),
                    Formatting.RED);
            return;
        }
        if (!ability.activate(player, data)) return;

        if (!free) data.setCurrentSe(data.currentSe() - ability.seCost());
        if (ability instanceof ToggleAbility) {
            SpiritToggles.set(data, ability.id(), true);
        } else {
            data.setCooldown(ability.id(), ability.cooldownTicks());
        }
    }

    private static void ultimate(ServerPlayerEntity player, SpiritData data, InnateTechnique technique) {
        if (!player.isCreative() && data.fraction() < technique.ultimateThreshold()) {
            actionBar(player, Text.translatable("message.spiritarts.ultimate_threshold",
                    Math.round(technique.ultimateThreshold() * 100)), Formatting.RED);
            return;
        }
        technique.activateUltimate(player);
    }

    /** Called every server tick for every player, before the SE sync. */
    public static void tickPlayer(ServerPlayerEntity player, SpiritData data) {
        data.tickCooldowns();
        if (data.activeToggles().isEmpty()) return;

        InnateTechnique technique = techniqueOf(player);
        for (Identifier id : new ArrayList<>(data.activeToggles())) {
            ToggleAbility toggle = findToggle(technique, id);
            if (toggle == null) { // technique changed under us
                SpiritToggles.set(data, id, false);
                continue;
            }
            if (!player.isAlive()) {
                disableToggle(player, data, toggle, true);
                continue;
            }
            if (!player.isCreative()) {
                if (data.currentSe() < toggle.drainPerTick()) {
                    disableToggle(player, data, toggle, true);
                    actionBar(player, Text.translatable("message.spiritarts.toggle_depleted", toggle.name()),
                            Formatting.RED);
                    continue;
                }
                data.setCurrentSe(data.currentSe() - toggle.drainPerTick());
            }
            toggle.onTick(player, data);
        }
    }

    public static void disableToggle(ServerPlayerEntity player, SpiritData data, ToggleAbility toggle,
                                     boolean startCooldown) {
        if (!data.isToggleActive(toggle.id())) return;
        SpiritToggles.set(data, toggle.id(), false);
        toggle.onDisable(player, data);
        if (startCooldown) data.setCooldown(toggle.id(), toggle.cooldownTicks());
    }

    /** Shut down every running toggle (logout, death, technique swap). */
    public static void disableAllToggles(ServerPlayerEntity player, boolean startCooldown) {
        SpiritData data = SpiritEnergy.get(player);
        InnateTechnique technique = techniqueOf(player);
        for (Identifier id : new ArrayList<>(data.activeToggles())) {
            ToggleAbility toggle = findToggle(technique, id);
            if (toggle != null) disableToggle(player, data, toggle, startCooldown);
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

    /** First join: hand out a random registered technique (if enabled in config). */
    public static void rollStartingTechnique(ServerPlayerEntity player) {
        SpiritData data = SpiritEnergy.get(player);
        if (data.techniqueRolled()) return;
        data.markTechniqueRolled();
        if (!SpiritConfig.AUTO_ASSIGN_TECHNIQUE || data.hasTechnique()) return;
        List<InnateTechnique> all = new ArrayList<>(TechniqueRegistry.all());
        if (all.isEmpty()) return;
        InnateTechnique pick = all.get(player.getRandom().nextInt(all.size()));
        setTechnique(player, pick.id());
        player.sendMessage(Text.translatable("message.spiritarts.technique_awakened", pick.name())
                .formatted(Formatting.LIGHT_PURPLE));
    }

    @Nullable
    private static ToggleAbility findToggle(@Nullable InnateTechnique technique, Identifier id) {
        if (technique == null) return null;
        for (Ability a : technique.abilities()) {
            if (a instanceof ToggleAbility t && a.id().equals(id)) return t;
        }
        return null;
    }

    public static void actionBar(ServerPlayerEntity player, Text text, Formatting color) {
        player.sendMessage(text.copy().formatted(color), true);
    }
}
