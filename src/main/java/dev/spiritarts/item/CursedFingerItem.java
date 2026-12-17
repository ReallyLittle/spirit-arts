package dev.spiritarts.item;

import dev.spiritarts.ability.vessel.Fingers;
import dev.spiritarts.ability.vessel.VesselRules;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

/** One of Sukuna's twenty fingers. Only a Vessel can eat it; anyone else's body rejects it and keeps the item. */
public class CursedFingerItem extends Item {
    public CursedFingerItem(Settings settings) { super(settings); }

    @Override public UseAction getUseAction(ItemStack stack) { return UseAction.EAT; }

    @Override public int getMaxUseTime(ItemStack stack, LivingEntity user) { return 32; }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        return ItemUsage.consumeHeldItem(world, user, hand);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!(user instanceof ServerPlayerEntity p)) return stack;
        int have = Fingers.get(p);
        switch (VesselRules.eat(Fingers.isVessel(p), have)) {
            case NOT_VESSEL -> {
                p.sendMessage(Text.translatable("message.spiritarts.vessel.rejects").formatted(Formatting.DARK_RED), true);
                p.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_HURT, SoundCategory.PLAYERS, 1f, 0.6f);
                return stack;
            }
            case FULL -> {
                p.sendMessage(Text.translatable("message.spiritarts.vessel.full").formatted(Formatting.DARK_RED), true);
                return stack;
            }
            case OK -> {}
        }
        Fingers.set(p, have + 1);
        if (!p.isCreative()) stack.decrement(1);
        ServerWorld w = p.getServerWorld();
        w.spawnParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.8, 0.5, 0.05);
        w.spawnParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 0.6f, 1.4f);
        p.sendMessage(Text.translatable("message.spiritarts.vessel.ate", have + 1, VesselRules.MAX_FINGERS).formatted(Formatting.RED), true);
        return stack;
    }
}
