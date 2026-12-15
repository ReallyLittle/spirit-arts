package dev.spiritarts.combat;

/** Duck interface mixed into PlayerEntity: "is the swing in progress a Critical Soul Strike?" */
public interface SoulStrikeState {
    /** Returns true once if the current swing was primed, then clears the flag. */
    boolean spiritarts$consumeSoulStrike();
}
