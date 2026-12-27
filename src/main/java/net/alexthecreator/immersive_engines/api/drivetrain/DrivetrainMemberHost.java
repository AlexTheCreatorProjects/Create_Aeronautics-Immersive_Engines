package net.alexthecreator.immersive_engines.api.drivetrain;

import net.alexthecreator.immersive_engines.api.ImmersiveEnginesApi;

/**
 * A block entity that owns a {@link RotatingMember} (engine controller, consumer). Its server tick must call
 * {@link ImmersiveEnginesApi#touchMember} every tick in which the member may be simulated; a member that is not
 * touched in a tick freezes its whole group for that tick.
 */
public interface DrivetrainMemberHost {
    RotatingMember drivetrainMember();

    /** Called after the member was stepped (mark dirty, sync). */
    default void afterDrivetrainStep() {
    }
}
