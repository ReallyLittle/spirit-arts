package dev.spiritarts.ability.doll;

import java.util.UUID;

/** A caster's open doll screen: only they may pick, once, before the window closes. */
public final class PendingPick {
    private final UUID owner;
    private final long deadline;
    private boolean used;

    public PendingPick(UUID owner, long startTick) {
        this.owner = owner;
        this.deadline = startTick + DollRules.PICK_TICKS;
    }

    public boolean accept(UUID sender, long now) {
        if (used || !owner.equals(sender) || expired(now)) return false;
        used = true;
        return true;
    }

    public boolean expired(long now) { return now >= deadline; }
}
