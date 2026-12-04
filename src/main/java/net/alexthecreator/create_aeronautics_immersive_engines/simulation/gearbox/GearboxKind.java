package net.alexthecreator.create_aeronautics_immersive_engines.simulation.gearbox;

/**
 * The two gearbox multiblocks. Both are horizontal boxes 3 high and 3 deep; the controller sits in the middle of one
 * long side face, and input/output are the centres of the two end faces: input on the controller's left, output on
 * its right (as seen by a player looking at the controller's front).
 */
public enum GearboxKind {
    /** 3×3×5, compound two-stage gear selection ({@link CompoundGearSelector}). */
    MECHANICAL(2),
    /** 3×3×3, continuously variable ({@link CvtRatioControl}); higher crafting cost only. */
    ADVANCED(1);

    /** Distance from the controller column to each end face (length = 2 · halfLength + 1). */
    private final int halfLength;

    GearboxKind(int halfLength) {
        this.halfLength = halfLength;
    }

    public int halfLength() {
        return halfLength;
    }

    public int length() {
        return 2 * halfLength + 1;
    }

    public RatioControl newRatioControl() {
        return this == MECHANICAL ? new CompoundGearSelector() : new CvtRatioControl();
    }
}
