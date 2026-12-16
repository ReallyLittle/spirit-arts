package dev.spiritarts.combat;

/** Duck interface mixed into PlayerEntity: "is the swing in progress a Black Flash?" */
public interface BlackFlashState {
    /** Returns true once if the current swing was primed, then clears the flag. */
    boolean spiritarts$consumeBlackFlash();

    /** Vanilla's ticks-since-last-swing counter, for the client's timing cue. */
    int spiritarts$ticksSinceSwing();
}
