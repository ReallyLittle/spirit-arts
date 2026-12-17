package dev.spiritarts.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

/** A purely visual orb (Hollow Purple's Blue and Red while charging), moved by the server. Never saved. */
public class OrbFxEntity extends Entity {
    private static final TrackedData<Integer> COLOR = DataTracker.registerData(OrbFxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> SIZE = DataTracker.registerData(OrbFxEntity.class, TrackedDataHandlerRegistry.FLOAT);

    public OrbFxEntity(EntityType<? extends OrbFxEntity> type, World world) {
        super(type, world);
        noClip = true;
        setNoGravity(true);
    }

    public int color() { return dataTracker.get(COLOR); }
    public float size() { return dataTracker.get(SIZE); }
    public void setLook(int argb, float size) { dataTracker.set(COLOR, argb); dataTracker.set(SIZE, size); }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient && age > 200) discard(); // whoever moves it forgot it
    }

    @Override protected void initDataTracker(DataTracker.Builder b) { b.add(COLOR, 0xFFFFFFFF); b.add(SIZE, 1f); }
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
