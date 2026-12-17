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

    /** Soul Grab's killing touch: ignores armour, enchantments and Resistance. */
    public static final net.minecraft.registry.RegistryKey<net.minecraft.entity.damage.DamageType> SOUL_RESHAPE =
            net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.DAMAGE_TYPE, SpiritArts.id("soul_reshape"));

    /** Bosses keep their souls: they can't be grabbed or released. */
    static final Set<EntityType<?>> BOSSES = Set.of(EntityType.WITHER, EntityType.ENDER_DRAGON, EntityType.WARDEN,
            EntityType.ELDER_GUARDIAN);

    /**
     * One slot, two uses. Touch a mob to shrink it into its head (a player gets a twisted limb); with nothing in reach,
     * a head you look at (placed) or hold grows back into its mob, fighting for you.
     */
    public static final AbilityType<SoulParams.SoulGrab> SOUL_GRAB = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("soul_grab"), SoulParams.SoulGrab.CODEC, (caster, data, a) -> {
                LivingEntity t = touched(caster, a.params().range());
                ServerWorld world = caster.getServerWorld();
                BlockPos placed = placedHead(caster, a.params().releaseRange());
                boolean head = placed != null || Heads.typeOf(caster.getMainHandStack()).isPresent();
                return switch (SoulRules.touch(t != null, head)) {
                    case GRAB -> grab(caster, world, t, a.params());
                    case RELEASE -> release(caster, world, placed, a.params());
                    case NOTHING -> fail(caster, "no_touch");
                };
            }, SoulParams.SoulGrab::placeholders));

    private static boolean grab(ServerPlayerEntity caster, ServerWorld world, LivingEntity t, SoulParams.SoulGrab p) {
        if (t instanceof ServerPlayerEntity pl && SoulRules.touchKills(pl.getHealth(), p.killHealth())) {
            // Badly hurt: Mahito simply reshapes their soul. They die and he keeps their head.
            Vec3d at = pl.getPos();
            pl.damage(world.getDamageSources().create(SOUL_RESHAPE, caster), Float.MAX_VALUE);
            world.playSound(null, at.x, at.y, at.z, SoundEvents.BLOCK_BONE_BLOCK_BREAK, SoundCategory.PLAYERS, 1.5f, 0.4f);
            if (!pl.isAlive()) { // a totem of undying still saves them
                ItemStack head = new ItemStack(net.minecraft.item.Items.PLAYER_HEAD);
                head.set(net.minecraft.component.DataComponentTypes.PROFILE, new net.minecraft.component.type.ProfileComponent(pl.getGameProfile()));
                world.spawnEntity(new net.minecraft.entity.ItemEntity(world, at.x, at.y + 0.5, at.z, head));
            }
            caster.swingHand(Hand.MAIN_HAND, true);
            return true;
        }
        if (t instanceof ServerPlayerEntity pl) {
            pl.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, p.twistTicks(), 1));
            pl.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, p.twistTicks(), 0));
            world.playSound(null, pl.getX(), pl.getY(), pl.getZ(), SoundEvents.BLOCK_BONE_BLOCK_BREAK, SoundCategory.PLAYERS, 1.2f, 0.6f);
            Allies.puff(pl);
            caster.swingHand(Hand.MAIN_HAND, true);
            return true;
        }
        if (Allies.isAllyOf(t, caster.getUuid())) return fail(caster, "already_yours");
        switch (SoulRules.grab(BOSSES.contains(t.getType()), t.getMaxHealth(), p.maxHealth())) {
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
    }

    private static boolean release(ServerPlayerEntity caster, ServerWorld world, BlockPos placed, SoulParams.SoulGrab p) {
        SoulParams.Allied allied = new SoulParams.Allied(p.releaseRange(), p.lifetimeTicks(), p.cap());
        if (placed != null) {
            EntityType<?> type = Heads.typeOf(world, placed).orElseThrow();
            if (BOSSES.contains(type)) return fail(caster, "boss");
            if (spawn(caster, type, Vec3d.ofBottomCenter(placed), allied, null) == null) return fail(caster, "cant_release");
            world.removeBlock(placed, false);
            caster.swingHand(Hand.MAIN_HAND, true);
            return true;
        }
        ItemStack held = caster.getMainHandStack();
        EntityType<?> type = Heads.typeOf(held).orElseThrow();
        if (BOSSES.contains(type)) return fail(caster, "boss");
        Vec3d at = caster.getPos().add(caster.getRotationVector().multiply(1, 0, 1).normalize().multiply(2));
        if (spawn(caster, type, at, allied, null) == null) return fail(caster, "cant_release");
        if (!caster.isCreative()) held.decrement(1);
        caster.swingHand(Hand.MAIN_HAND, true);
        return true;
    }

    /** A placed head the caster looks at, within reach. */
    private static BlockPos placedHead(ServerPlayerEntity caster, double range) {
        HitResult look = caster.raycast(range, 0f, false);
        if (look instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK
                && Heads.typeOf(caster.getServerWorld(), b.getBlockPos()).isPresent()) return b.getBlockPos();
        return null;
    }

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
