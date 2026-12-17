package dev.spiritarts.command;

import com.mojang.brigadier.CommandDispatcher;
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
                                .executes(ctx -> {
                                    Identifier id = IdentifierArgumentType.getIdentifier(ctx, "id");
                                    ResolvedTechnique technique = SpiritDefinitions.current().technique(id);
                                    if (technique == null) {
                                        ctx.getSource().sendError(Text.translatable("command.spiritarts.unknown_technique", id.toString()));
                                        return 0;
                                    }
                                    TechniqueManager.setTechnique(ctx.getSource().getPlayerOrThrow(), id);
                                    ctx.getSource().sendFeedback(() -> Text.translatable("command.spiritarts.technique_set", AbilityText.technique(technique.id())), false);
                                    return 1;
                                })))
                .then(literal("dome")
                        .then(literal("unlock").then(argument("targets", EntityArgumentType.players())
                                .executes(ctx -> setDome(ctx.getSource(), EntityArgumentType.getPlayers(ctx, "targets"), true))))
                        .then(literal("lock").then(argument("targets", EntityArgumentType.players())
                                .executes(ctx -> setDome(ctx.getSource(), EntityArgumentType.getPlayers(ctx, "targets"), false)))))
                .then(literal("cooldowns").then(literal("reset").executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                    SpiritEnergy.get(player).clearCooldowns();
                    SpiritEnergy.sync(player);
                    ctx.getSource().sendFeedback(() -> Text.translatable("command.spiritarts.cooldowns_reset"), false);
                    return 1;
                }))));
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
