package net.alexthecreator.create_aeronautics_immersive_engines.compat.computercraft;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.GiganticPropellerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.HighSpeedLargePropellerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.HighSpeedLargePropellerBlockEntity.ThrustDirection;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.GiganticRotor;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerMath;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerRotor;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Peripheral types {@code ie_propeller} (High-Speed Large Propeller) and {@code ie_gigantic_propeller} (Gigantic
 * Propeller controller). Main-thread functions; units RPM, pN, m/s. Thrust direction: "pull" (air drawn in through the
 * front, the ship is pulled towards the front) or "push".
 */
public final class PropellerPeripheral implements IPeripheral {
    private final BlockEntity propeller;

    public PropellerPeripheral(HighSpeedLargePropellerBlockEntity propeller) {
        this.propeller = propeller;
    }

    public PropellerPeripheral(GiganticPropellerBlockEntity propeller) {
        this.propeller = propeller;
    }

    @Override
    public String getType() {
        return propeller instanceof GiganticPropellerBlockEntity ? "ie_gigantic_propeller" : "ie_propeller";
    }

    @Override
    public Object getTarget() {
        return propeller;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof PropellerPeripheral o && o.propeller == propeller;
    }

    private PropellerRotor rotor() {
        return propeller instanceof GiganticPropellerBlockEntity g ? g.rotor() : ((HighSpeedLargePropellerBlockEntity) propeller).rotor();
    }

    /** Input shaft speed. */
    @LuaFunction(mainThread = true)
    public final double getRpm() {
        return rotor().rpm();
    }

    /** Rotor speed (after the gigantic hub's reduction gear; equal to getRpm() for the large propeller). */
    @LuaFunction(mainThread = true)
    public final double getRotorRpm() {
        return rotor().rotorRpm();
    }

    /** Thrust as applied to the ship (less while the ship moves along the thrust axis), pN. */
    @LuaFunction(mainThread = true)
    public final double getThrust() {
        return propeller instanceof GiganticPropellerBlockEntity g ? g.effectiveThrustPn()
                : ((HighSpeedLargePropellerBlockEntity) propeller).effectiveThrustPn();
    }

    /** Thrust with the ship standing still, pN. */
    @LuaFunction(mainThread = true)
    public final double getStaticThrust() {
        return rotor().thrustPn();
    }

    @LuaFunction(mainThread = true)
    public final double getAirflow() {
        return rotor().airflowMs();
    }

    /** Blade wear, 0..100 % (breaks at 100). */
    @LuaFunction(mainThread = true)
    public final double getWear() {
        return 100.0 * rotor().fatigue() / PropellerMath.FATIGUE_LIMIT;
    }

    @LuaFunction(mainThread = true)
    public final double getSafeRpm() {
        return rotor().spec().safeRpm();
    }

    @LuaFunction(mainThread = true)
    public final boolean isOnShip() {
        return propeller instanceof GiganticPropellerBlockEntity g ? g.isOnShip()
                : ((HighSpeedLargePropellerBlockEntity) propeller).isOnShip();
    }

    @LuaFunction(mainThread = true)
    public final String getThrustDirection() {
        ThrustDirection direction = propeller instanceof GiganticPropellerBlockEntity g ? g.thrustDirection()
                : ((HighSpeedLargePropellerBlockEntity) propeller).thrustDirectionSetting();
        return direction == ThrustDirection.TOWARDS_FRONT ? "pull" : "push";
    }

    /** "pull" or "push". */
    @LuaFunction(mainThread = true)
    public final void setThrustDirection(String direction) throws LuaException {
        ThrustDirection value = switch (direction.toLowerCase(Locale.ROOT)) {
            case "pull" -> ThrustDirection.TOWARDS_FRONT;
            case "push" -> ThrustDirection.TOWARDS_BACK;
            default -> throw new LuaException("direction must be \"pull\" or \"push\"");
        };
        if (propeller instanceof GiganticPropellerBlockEntity g) {
            g.setThrustDirection(value);
        } else {
            ((HighSpeedLargePropellerBlockEntity) propeller).setThrustDirection(value);
        }
    }

    /** Gigantic propeller: housing complete. Always true for the large propeller. */
    @LuaFunction(mainThread = true)
    public final boolean isFormed() {
        return !(propeller instanceof GiganticPropellerBlockEntity g) || g.isFormed();
    }

    /** Gigantic propeller: mounted rotor radius in blocks, or nil without a rotor (the large propeller: 4). */
    @LuaFunction(mainThread = true)
    public final @Nullable Integer getRotorRadius() {
        if (propeller instanceof GiganticPropellerBlockEntity g) {
            GiganticRotor rotor = g.mountedRotor();
            return rotor == null ? null : rotor.radiusBlocks();
        }
        return (int) PropellerMath.LARGE_ROTOR_RADIUS_BLOCKS;
    }
}
