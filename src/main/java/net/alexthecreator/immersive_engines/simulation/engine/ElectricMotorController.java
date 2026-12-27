package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;

/**
 * Electric motor. Uses the shared engine model with a definition shaped like a motor: full torque from
 * standstill falling with speed (peak torque at 0 RPM), no idle governor (lever 0 = no torque), never stalls (stall speed
 * 0), no starter (on at once). Its "fuel" is energy: the engine type turns each fuel unit into FE from the energy buffer,
 * so the definition's BSFC sets FE per shaft energy. An empty buffer only pauses it (notice "not enough energy").
 */
public class ElectricMotorController extends EngineController {
    public ElectricMotorController(EngineDefinition definition) {
        super(definition);
    }

    @Override
    protected boolean isElectric() {
        return true;
    }

    @Override
    protected boolean ignitionPossible(double rpm, double temperatureC) {
        return true;
    }
}
