package dev.spiritarts.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancement.criterion.AbstractCriterion;
import net.minecraft.predicate.entity.EntityPredicate;
import net.minecraft.predicate.entity.LootContextPredicate;
import net.minecraft.server.network.ServerPlayerEntity;

/** Advancement trigger {@code spiritarts:goal} with {@code "conditions": {"goal": "<id>"}}. */
public class GoalCriterion extends AbstractCriterion<GoalCriterion.Conditions> {
    @Override
    public Codec<Conditions> getConditionsCodec() { return Conditions.CODEC; }

    public void trigger(ServerPlayerEntity player, String goal) {
        trigger(player, c -> c.goal().equals(goal));
    }

    public record Conditions(Optional<LootContextPredicate> player, String goal) implements AbstractCriterion.Conditions {
        public static final Codec<Conditions> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.LOOT_CONTEXT_PREDICATE_CODEC.optionalFieldOf("player").forGetter(Conditions::player),
                Codec.STRING.fieldOf("goal").forGetter(Conditions::goal)
        ).apply(i, Conditions::new));
    }
}
