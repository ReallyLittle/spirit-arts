package dev.spiritarts.entity;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.ZombieVillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * A villager Mahito has reshaped: no longer a person. Reuses the zombie villager's body and AI; the client draws it
 * grey, stretched and twisted (TransfiguredHumanRenderer). It can't be cured, doesn't burn and calls no reinforcements.
 */
public class TransfiguredHumanEntity extends ZombieVillagerEntity {
    public TransfiguredHumanEntity(EntityType<? extends ZombieVillagerEntity> type, World world) {
        super(type, world);
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, @Nullable EntityData data) {
        EntityData d = super.initialize(world, difficulty, reason, data);
        setBaby(false);
        setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) equipStack(slot, ItemStack.EMPTY);
        var reinforce = getAttributeInstance(EntityAttributes.ZOMBIE_SPAWN_REINFORCEMENTS);
        if (reinforce != null) reinforce.setBaseValue(0);
        return d;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (getWorld() instanceof net.minecraft.server.world.ServerWorld w) dev.spiritarts.ability.soul.VillagerFear.fromTransfigured(w, this);
    }

    @Override
    protected boolean burnsInDaylight() { return false; }

    @Override
    protected boolean canConvertInWater() { return false; }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) { return ActionResult.PASS; } // can't be cured

    @Override
    public float getSoundPitch() { return 0.5f + random.nextFloat() * 0.1f; }
}
