package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.alexthecreator.create_aeronautics_immersive_engines.config.IEConfig;

/**
 * When a formed controller re-validates its structure from its own tick. Event-driven re-checks (a member changed,
 * start request) are separate and always happen.
 * <ul>
 *   <li>Once on the first tick after load/formation ({@link #requestNow}) — establishes availability.</li>
 *   <li>While the structure is <i>unavailable</i> (a member chunk unloaded): every {@link #RETRY_TICKS}, always.
 *       Chunk loads fire no block change, so this is the recovery path and cannot be switched off.</li>
 *   <li>While available: every {@link IEConfig#structureValidationInterval()} ticks, or never if the periodic backstop
 *       is disabled — unless the structure has members that cannot report changes (e.g. Create's Andesite Casing in
 *       gearboxes, {@link #alwaysPeriodic()}): then every {@link #RETRY_TICKS} even with the backstop disabled, since
 *       that check is their only change detection.</li>
 * </ul>
 */
public final class StructureCheckSchedule {
    public static final int RETRY_TICKS = 20;

    private final boolean alwaysPeriodic;
    private boolean pending = true;
    private int ticksSinceCheck;

    public StructureCheckSchedule() {
        this(false);
    }

    private StructureCheckSchedule(boolean alwaysPeriodic) {
        this.alwaysPeriodic = alwaysPeriodic;
    }

    /** For structures whose members include blocks without change callbacks. */
    public static StructureCheckSchedule alwaysPeriodic() {
        return new StructureCheckSchedule(true);
    }

    /** Re-check on the next tick. */
    public void requestNow() {
        pending = true;
    }

    /** Call once per server tick while formed; true = validate now. */
    public boolean tick(boolean available) {
        ticksSinceCheck++;
        int interval = available ? IEConfig.structureValidationInterval() : RETRY_TICKS;
        if (interval <= 0 && alwaysPeriodic) {
            interval = RETRY_TICKS;
        }
        if (pending || (interval > 0 && ticksSinceCheck >= interval)) {
            pending = false;
            ticksSinceCheck = 0;
            return true;
        }
        return false;
    }
}
