package dev.spiritarts.dome;

import dev.spiritarts.data.DomeDefinition;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** One dome that is up right now. */
public final class ActiveDome {
    private final UUID id;
    private final UUID owner;
    private final RegistryKey<World> world;
    private final Vec3d center;
    private final BlockPos centerPos;
    private final ResolvedDome<?> dome;
    private final Set<UUID> trapped = new HashSet<>();
    private final Map<UUID, Integer> exposure = new HashMap<>();
    /** Last position of each entity that was on the correct side of the wall. */
    final Map<UUID, Vec3d> lastGood = new HashMap<>();
    private int ticks;
    private float wallHp;
    private float clashStrength = ClashMath.START;
    @Nullable private ActiveDome clashWith;
    /** The newer dome of a clash: it uses the older dome's wall and places no blocks of its own. */
    private boolean nested;
    private BarrierSnapshot snapshot;
    @Nullable private ServerWorld serverWorld;

    public ActiveDome(UUID id, UUID owner, RegistryKey<World> world, Vec3d center, ResolvedDome<?> dome) {
        this.id = id;
        this.owner = owner;
        this.world = world;
        this.center = center;
        this.centerPos = BlockPos.ofFloored(center);
        this.dome = dome;
        this.wallHp = dome.definition().wallHp();
        this.snapshot = BarrierSnapshot.empty(id, world);
    }

    public UUID id() { return id; }
    public UUID owner() { return owner; }
    public RegistryKey<World> world() { return world; }
    public Vec3d center() { return center; }
    public BlockPos centerPos() { return centerPos; }
    public ResolvedDome<?> dome() { return dome; }
    public DomeDefinition definition() { return dome.definition(); }
    public int radius() { return dome.definition().radius(); }
    public Set<UUID> trapped() { return trapped; }

    public int ticks() { return ticks; }
    void tickAge() { ticks++; }
    public int ticksLeft() { return Math.max(0, definition().maxDurationTicks() - ticks); }

    public float wallHp() { return wallHp; }
    void setWallHp(float v) { wallHp = v; }

    public float clashStrength() { return clashStrength; }
    void setClashStrength(float v) { clashStrength = v; }
    @Nullable public ActiveDome clashWith() { return clashWith; }
    void setClashWith(@Nullable ActiveDome other) { clashWith = other; }
    public boolean nested() { return nested; }
    void setNested(boolean v) { nested = v; }

    /** The live world, once the dome is open (null in tests). */
    @Nullable public ServerWorld serverWorld() { return serverWorld; }
    void setServerWorld(ServerWorld w) { serverWorld = w; }

    public BarrierSnapshot snapshot() { return snapshot; }
    void setSnapshot(BarrierSnapshot s) { snapshot = s; }

    public void addExposure(UUID entity) { exposure.merge(entity, 1, Integer::sum); }
    public int exposure(UUID entity) { return exposure.getOrDefault(entity, 0); }
    public Map<UUID, Integer> exposures() { return exposure; }
}
