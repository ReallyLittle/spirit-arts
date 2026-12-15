package dev.spiritarts.client;

import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.network.SyncSpiritPayload;
import net.minecraft.util.Identifier;

/** Client mirror of the local player's Spirit Energy, fed by SyncSpiritPayload. */
public final class ClientSpiritState {
    private ClientSpiritState() {}

    public static boolean received;
    public static float currentSe;
    public static float maxSe = 1f;
    public static Identifier techniqueId = SpiritData.NO_TECHNIQUE;
    public static int selectedAbility;
    public static boolean reinforcing;
    public static int zoneTicks;
    public static int[] cooldowns = new int[3];
    public static int activeMask;

    /** What the HUD dome icon shows. Domes arrive in Project 2; until then it stays hidden. */
    public enum DomeState { HIDDEN, READY, BACKLASH, BURNOUT }

    public static DomeState domeState = DomeState.HIDDEN;

    static void apply(SyncSpiritPayload p) {
        received = true;
        currentSe = p.currentSe();
        maxSe = Math.max(1f, p.maxSe());
        techniqueId = p.techniqueId();
        selectedAbility = p.selectedAbility();
        reinforcing = p.reinforcing();
        zoneTicks = p.zoneTicks();
        cooldowns = p.cooldowns();
        activeMask = p.activeMask();
    }

    public static int cooldown(int index) {
        return index >= 0 && index < cooldowns.length ? cooldowns[index] : 0;
    }

    public static boolean isActive(int index) {
        return (activeMask & (1 << index)) != 0;
    }

    static void reset() {
        received = false;
        currentSe = 0f;
        maxSe = 1f;
        techniqueId = SpiritData.NO_TECHNIQUE;
        selectedAbility = 0;
        reinforcing = false;
        zoneTicks = 0;
        cooldowns = new int[3];
        activeMask = 0;
        domeState = DomeState.HIDDEN;
    }
}
