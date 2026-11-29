package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.neoforged.neoforge.energy.EnergyStorage;

/**
 * FE buffer for the electric starter. Externally it only accepts energy (cables/batteries cannot pull it back out);
 * the engine consumes it internally through {@link #consume}.
 */
public class EngineEnergyStorage extends EnergyStorage {
    private final Runnable onChanged;

    public EngineEnergyStorage(int capacity, int maxReceive, Runnable onChanged) {
        super(capacity, maxReceive, 0);
        this.onChanged = onChanged;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        int received = super.receiveEnergy(toReceive, simulate);
        if (received > 0 && !simulate) {
            onChanged.run();
        }
        return received;
    }

    public int consume(int amount, boolean simulate) {
        int consumed = Math.min(energy, Math.max(0, amount));
        if (!simulate && consumed > 0) {
            energy -= consumed;
            onChanged.run();
        }
        return consumed;
    }
}
