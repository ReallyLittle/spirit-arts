package dev.spiritarts.ability.soul;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;
import dev.spiritarts.dome.gamble.Standoff;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Optional;
import java.util.Set;

/** Idle Transfiguration (Mahito): Soul Grab, Release and Reshape. */
public final class SoulAbilities {
    private SoulAbilities() {}

    /** Bosses keep their souls: they can't be grabbed or released. */
    static final Set<EntityType<?>> BOSSES = Set.of(EntityType.WITHER, EntityType.ENDER_DRAGON, EntityType.WARDEN,
            EntityType.ELDER_GUARDIAN);

    /** Touch a mob to shrink it into its head; touch a player to twist a limb. */
    public static final AbilityType<SoulParams.SoulGrab> SOUL_GRAB = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("soul_grab"), SoulParams.SoulGrab.CODEC, (caster, data, a) -> {
                LivingEntity t = touched(caster, a.params().range());
                if (t == null) return fail(caster, "no_touch");
                ServerWorld world = caster.getServerWorld();
                if (t instanceof ServerPlayerEntity p) {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, a.params().twistTicks(), 1));
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, a.params().twistTicks(), 0));
                    world.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_BONE_BLOCK_BREAK, SoundCategory.PLAYERS, 1.2f, 0.6f);
                    Allies.puff(p);
                    caster.swingHand(Hand.MAIN_HAND, true);
                    return true;
                }
                if (Allies.isAllyOf(t, caster.getUuid())) return fail(caster, "already_yours");
                switch (SoulRules.grab(BOSSES.contains(t.getType()), t.getMaxHealth(), a.params().maxHealth())) {
                    case BOSS -> { return fail(caster, "boss"); }
                    case TOO_STRONG -> { return fail(caster, "too_strong"); }
                    default -> {}
                }
                Optional<ItemStack> head = Heads.headFor(world, t);
                if (head.isEmpty()) return fail(caster, "no_head");
                Allies.crumble(t);
                caster.getInventory().offerOrDrop(head.get());
                caster.swingHand(Hand.MAIN_HAND, true);
                return true;
            }, SoulParams.SoulGrab::placeholders));

    /** Grow a head back into its mob, fighting for you: the placed head you look at, or the one in your hand. */
    public static final AbilityType<SoulParams.Allied> RELEASE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("release"), SoulParams.Allied.CODEC, (caster, data, a) -> {
                ServerWorld world = caster.getServerWorld();
                HitResult look = caster.raycast(a.params().range(), 0f, false);
                Optional<EntityType<?>> type = Optional.empty();
                Vec3d at = null;
                if (look instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) {
                    BlockPos pos = b.getBlockPos();
                    type = Heads.typeOf(world, pos);
                    if (type.isPresent()) {
                        if (BOSSES.contains(type.get())) return fail(caster, "boss");
                        if (spawn(caster, type.get(), Vec3d.ofBottomCenter(pos), a.params(), null) == null) return fail(caster, "cant_release");
                        world.removeBlock(pos, false);
                        return true;
                    }
                }
                ItemStack held = caster.getMainHandStack();
                type = Heads.typeOf(held);
                if (type.isEmpty()) return fail(caster, "no_head_held");
                if (BOSSES.contains(type.get())) return fail(caster, "boss");
                Vec3d fwd = caster.getRotationVector().multiply(1, 0, 1).normalize().multiply(2);
                at = caster.getPos().add(fwd);
                if (spawn(caster, type.get(), at, a.params(), null) == null) return fail(caster, "cant_release");
                if (!caster.isCreative()) held.decrement(1);
                caster.swingHand(Hand.MAIN_HAND, true);
                return true;
            }, SoulParams.Allied::placeholders));

    /** Touch a harmless animal and reshape it into a fighter on the spot. */
    public static final AbilityType<SoulParams.Allied> RESHAPE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("reshape"), SoulParams.Allied.CODEC, (caster, data, a) -> {
                LivingEntity t = touched(caster, a.params().range());
                if (t == null) return fail(caster, "no_touch");
                if (Allies.isAlly(t)) return fail(caster, "cant_reshape");
                Optional<String> into = SoulRules.reshapeInto(Registries.ENTITY_TYPE.getId(t.getType()).toString());
                if (into.isEmpty()) return fail(caster, "cant_reshape");
                EntityType<?> type = Registries.ENTITY_TYPE.get(Identifier.of(into.get()));
                MobEntity m = spawn(caster, type, t.getPos(), a.params(), t);
                if (m == null) return fail(caster, "cant_reshape");
                caster.getServerWorld().playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.ENTITY_ZOMBIE_VILLAGER_CONVERTED,
                        SoundCategory.PLAYERS, 1f, 0.8f);
                Allies.crumble(t);
                caster.swingHand(Hand.MAIN_HAND, true);
                return true;
            }, SoulParams.Allied::placeholders));

    /** Creates {@code type} at {@code at} as the caster's ally. Ravagers come out with half health. */
    private static MobEntity spawn(ServerPlayerEntity caster, EntityType<?> type, Vec3d at, SoulParams.Allied p, Entity facing) {
        ServerWorld world = caster.getServerWorld();
        if (!(type.create(world) instanceof MobEntity mob)) return null;
        float yaw = facing != null ? facing.getYaw() : caster.getYaw();
        mob.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0f);
        mob.setHeadYaw(yaw);
        mob.setBodyYaw(yaw);
        mob.initialize(world, world.getLocalDifficulty(mob.getBlockPos()), SpawnReason.MOB_SUMMONED, null);
        if (type == EntityType.RAVAGER) {
            var hp = mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            if (hp != null) hp.setBaseValue(hp.getBaseValue() / 2);
            mob.setHealth(mob.getMaxHealth());
        }
        Allies.add(caster, mob, p.lifetimeTicks(), p.cap());
        world.spawnEntity(mob);
        Allies.puff(mob);
        return mob;
    }

    /** The living thing under the crosshair within reach, unless a block is in the way. */
    private static LivingEntity touched(ServerPlayerEntity p, double range) {
        Vec3d eye = p.getEyePos();
        Vec3d dir = p.getRotationVec(1f);
        Vec3d end = eye.add(dir.multiply(range));
        Box box = p.getBoundingBox().stretch(dir.multiply(range)).expand(1);
        EntityHitResult hit = ProjectileUtil.raycast(p, eye, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && !Standoff.frozen(e), range * range);
        if (hit == null) return null;
        HitResult block = p.getWorld().raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, p));
        if (block.getType() != HitResult.Type.MISS && block.getPos().squaredDistanceTo(eye) < hit.getPos().squaredDistanceTo(eye)) return null;
        return (LivingEntity) hit.getEntity();
    }

    private static boolean fail(ServerPlayerEntity caster, String key) {
        caster.sendMessage(Text.translatable("message.spiritarts.soul." + key).formatted(Formatting.RED), true);
        return false;
    }

    public static void init() {}
}
