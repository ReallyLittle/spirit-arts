package dev.spiritarts.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.spiritarts.SpiritArts;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.ability.AbilityText;
import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.technique.PickerManager;
import dev.spiritarts.technique.TechniqueManager;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.util.Identifier;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import java.util.Collection;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.function.BiConsumer;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Debug command: /spirit fill | set <value> | max <value>
 *                /spirit technique <id> | technique clear | cooldowns reset
 */
public final class SpiritCommand {
    private SpiritCommand() {}

    /** Frees the player's character (it goes back in the pool) and makes them roll again. */
    private static int clearTechnique(ServerCommandSource src, ServerPlayerEntity player) {
        TechniqueManager.setTechnique(player, SpiritData.NO_TECHNIQUE);
        PickerManager.open(player);
        src.sendFeedback(() -> Text.translatable("command.spiritarts.technique_cleared"), false);
        return 1;
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access,
                                CommandManager.RegistrationEnvironment env) {
        dispatcher.register(literal("spirit")
                .requires(src -> src.hasPermissionLevel(2))
                .then(literal("fill").executes(ctx -> apply(ctx.getSource(), (d, v) -> d.setCurrentSe(d.maxSe()), 0f)))
                .then(literal("set").then(argument("value", FloatArgumentType.floatArg(0f)).executes(ctx ->
                        apply(ctx.getSource(), SpiritData::setCurrentSe, FloatArgumentType.getFloat(ctx, "value")))))
                .then(literal("max").then(argument("value", FloatArgumentType.floatArg(1f)).executes(ctx ->
                        apply(ctx.getSource(), SpiritData::setMaxSe, FloatArgumentType.getFloat(ctx, "value")))))
                .then(literal("technique")
                        .then(literal("clear").executes(ctx -> clearTechnique(ctx.getSource(), ctx.getSource().getPlayerOrThrow()))
                                .then(argument("player", EntityArgumentType.player()).executes(ctx ->
                                        clearTechnique(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player")))))
                        .then(argument("id", IdentifierArgumentType.identifier())
                                .suggests((ctx, builder) -> CommandSource.suggestIdentifiers(
                                        SpiritDefinitions.current().techniques().stream().map(ResolvedTechnique::id), builder))
                                .executes(ctx -> setTechnique(ctx.getSource(), IdentifierArgumentType.getIdentifier(ctx, "id"), ctx.getSource().getPlayerOrThrow()))
                                .then(argument("player", EntityArgumentType.player()).executes(ctx ->
                                        setTechnique(ctx.getSource(), IdentifierArgumentType.getIdentifier(ctx, "id"), EntityArgumentType.getPlayer(ctx, "player"))))))
                .then(literal("who").executes(ctx -> who(ctx.getSource())))
                .then(literal("reload").executes(ctx -> {
                    SpiritArts.loadConfigs();
                    ctx.getSource().sendFeedback(() -> Text.translatable("command.spiritarts.reloaded"), true);
                    return 1;
                }))
                .then(literal("fingers").then(argument("player", EntityArgumentType.player())
                        .then(argument("count", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, dev.spiritarts.ability.vessel.VesselRules.MAX_FINGERS))
                                .executes(ctx -> {
                                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                                    int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "count");
                                    dev.spiritarts.ability.vessel.Fingers.set(p, n);
                                    ctx.getSource().sendFeedback(() -> Text.translatable("command.spiritarts.fingers_set", p.getDisplayName(), n), true);
                                    return 1;
                                }))))
                .then(literal("dome")
                        .then(literal("unlock").then(argument("targets", EntityArgumentType.players())
                                .executes(ctx -> setDome(ctx.getSource(), EntityArgumentType.getPlayers(ctx, "targets"), true))))
                        .then(literal("lock").then(argument("targets", EntityArgumentType.players())
                                .executes(ctx -> setDome(ctx.getSource(), EntityArgumentType.getPlayers(ctx, "targets"), false)))))
                .then(literal("cooldowns").then(literal("reset")
                        .executes(ctx -> resetCooldowns(ctx.getSource(), ctx.getSource().getPlayerOrThrow()))
                        .then(argument("player", EntityArgumentType.player()).executes(ctx ->
                                resetCooldowns(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player")))))));
    }

    private static int setTechnique(ServerCommandSource source, Identifier id, ServerPlayerEntity player) {
        ResolvedTechnique technique = SpiritDefinitions.current().technique(id);
        if (technique == null) {
            source.sendError(Text.translatable("command.spiritarts.unknown_technique", id.toString()));
            return 0;
        }
        TechniqueManager.setTechnique(player, id);
        source.sendFeedback(() -> Text.translatable("command.spiritarts.technique_set_for", player.getDisplayName(), AbilityText.technique(technique.id())), true);
        return 1;
    }

    private static int resetCooldowns(ServerCommandSource source, ServerPlayerEntity player) {
        SpiritEnergy.get(player).clearCooldowns();
        SpiritEnergy.sync(player);
        source.sendFeedback(() -> Text.translatable("command.spiritarts.cooldowns_reset_for", player.getDisplayName()), true);
        return 1;
    }

    /** Lists every character: who holds it, or that it's free. */
    private static int who(ServerCommandSource source) {
        var held = dev.spiritarts.technique.Claims.get(source.getServer()).holders();
        source.sendFeedback(() -> Text.translatable("command.spiritarts.who_header").formatted(net.minecraft.util.Formatting.GOLD), false);
        for (ResolvedTechnique t : SpiritDefinitions.current().techniques()) {
            String name = held.get(t.id().toString());
            Text line = name == null
                    ? Text.translatable("command.spiritarts.who_free", AbilityText.technique(t.id())).formatted(net.minecraft.util.Formatting.GRAY)
                    : Text.translatable("command.spiritarts.who_held", AbilityText.technique(t.id()), name);
            source.sendFeedback(() -> line, false);
        }
        return held.size();
    }

    private static int setDome(ServerCommandSource source, Collection<ServerPlayerEntity> targets, boolean unlocked) {
        for (ServerPlayerEntity p : targets) {
            SpiritEnergy.get(p).setDomeUnlocked(unlocked);
            SpiritEnergy.sync(p);
        }
        int n = targets.size();
        source.sendFeedback(() -> Text.translatable(unlocked ? "command.spiritarts.dome_unlocked"
                : "command.spiritarts.dome_locked", n), true);
        return n;
    }

    private static int apply(ServerCommandSource source, BiConsumer<SpiritData, Float> op, float value)
            throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        SpiritData data = SpiritEnergy.get(player);
        op.accept(data, value);
        SpiritEnergy.sync(player);
        source.sendFeedback(() -> Text.translatable("command.spiritarts.set",
                Math.round(data.currentSe()), Math.round(data.maxSe())), false);
        return 1;
    }
}
