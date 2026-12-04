package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

/**
 * A block entity that owns a {@link RotatingMember} (engine controller, consumer). Its server tick must call
 * {@link HighSpeedNetworkManager#touch} every tick in which the member may be simulated; a member that is not
 * touched in a tick freezes its whole group for that tick.
 */
public interface DrivetrainMemberHost {
    RotatingMember drivetrainMember();

    /** Called after the member was stepped (mark dirty, sync). */
    default void afterDrivetrainStep() {
    }
}
