package net.alexthecreator.immersive_engines.simulation.engine;

/** Last reason/notice shown to the player (GUI). Ordinal is synced, so only append new values at the end. */
public enum EngineNotice {
    NONE,
    STRUCTURE_LOST,
    STRUCTURE_UNAVAILABLE,
    NO_ENERGY,
    NO_FUEL,
    START_FAILED,
    STALLED,
    OUT_OF_FUEL,
    OVERHEATED,
    TOO_HOT_TO_START,
    NOT_FORMED,
    DRIVETRAIN_UNAVAILABLE,
    DRIVEN_WHILE_OFF,
    /** Worn out (condition 0): seized; needs repair before it can start. */
    SEIZED,
    /** No starter (Prerelease11): it can only be started while the drivetrain turns it past its firing speed. */
    NO_STARTER,
    /** The fuel store holds a fluid this engine type does not burn (e.g. gasoline in a diesel). */
    WRONG_FUEL;

    public static EngineNotice byOrdinal(int ordinal) {
        EngineNotice[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NONE;
    }
}
