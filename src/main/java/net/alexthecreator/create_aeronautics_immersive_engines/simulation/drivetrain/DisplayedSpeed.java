package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

/**
 * A drivetrain block entity whose client-side animation follows a synced speed (engine crank, propeller rotors).
 *
 * <p>Normally the server's network solver decides the speed and syncs it. {@link #setDisplayedRpm} overrides only the
 * <b>client copy</b> used for animation, with no torque, load or power behind it, so any speed can be shown ("infinite
 * torque"). Used by Ponder scenes ({@code compat/ponder/IEPonderInstructions#setDrivetrainSpeed}), whose levels are
 * client-side and run no simulation. In a real world the next server sync overwrites it.
 */
public interface DisplayedSpeed {
    /** Sets the speed the client animation shows, in RPM of this block's input shaft (≥ 0). */
    void setDisplayedRpm(double rpm);
}
